package com.kestrelcommerce.platform.order;

import com.kestrelcommerce.platform.common.BadRequestException;
import com.kestrelcommerce.platform.common.IdempotencyConflictException;
import com.kestrelcommerce.platform.order.dto.CreateOrderRequest;
import com.kestrelcommerce.platform.order.dto.DirectOrderItemRequest;
import com.kestrelcommerce.platform.order.dto.OrderResponse;
import com.kestrelcommerce.platform.order.dto.ShippingAddressDto;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.*;

/**
 * Non-transactional facade wrapping OrderService.executeOrderPlacement so that concurrent
 * duplicate requests colliding on uk_orders_user_idempotency can recover cleanly by reading
 * the committed winning order in a new transaction after the losing transaction rolls back.
 */
@Component
public class OrderPlacementFacade {

    private static final Logger log = LoggerFactory.getLogger(OrderPlacementFacade.class);

    private final OrderService orderService;

    public OrderPlacementFacade(OrderService orderService) {
        this.orderService = orderService;
    }

    public record PlacementResult(OrderResponse order, boolean replayed) {
    }

    public PlacementResult placeOrder(UUID userId, String rawIdempotencyKey, CreateOrderRequest request) {
        String idempotencyKey = validateIdempotencyKey(rawIdempotencyKey);
        String fingerprint = computeFingerprint(request);

        Optional<OrderService.ExistingOrderSnapshot> existing =
                orderService.findExistingByIdempotencyKey(userId, idempotencyKey);
        if (existing.isPresent()) {
            return verifyAndReplay(userId, idempotencyKey, existing.get(), fingerprint);
        }

        try {
            OrderResponse created = orderService.executeOrderPlacement(userId, idempotencyKey, fingerprint, request);
            return new PlacementResult(created, false);
        } catch (DataIntegrityViolationException ex) {
            Optional<OrderService.ExistingOrderSnapshot> winner =
                    orderService.findExistingByIdempotencyKey(userId, idempotencyKey);
            if (winner.isPresent()) {
                log.info("idempotent_order_race_recovered userId={} idempotencyKey={}", userId, idempotencyKey);
                return verifyAndReplay(userId, idempotencyKey, winner.get(), fingerprint);
            }
            throw ex;
        }
    }

    private PlacementResult verifyAndReplay(
            UUID userId,
            String idempotencyKey,
            OrderService.ExistingOrderSnapshot snapshot,
            String requestFingerprint
    ) {
        if (!snapshot.requestFingerprint().equals(requestFingerprint)) {
            throw new IdempotencyConflictException(
                    "Idempotency-Key was already used with a different order request payload."
            );
        }
        log.info("idempotent_order_replayed userId={} orderId={} idempotencyKey={}",
                userId, snapshot.response().id(), idempotencyKey);
        return new PlacementResult(snapshot.response(), true);
    }

    private String validateIdempotencyKey(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new BadRequestException("MISSING_IDEMPOTENCY_KEY", "Idempotency-Key header is required.");
        }
        String key = raw.trim();
        if (key.length() > 128 || !key.matches("[A-Za-z0-9\\-_.:]+")) {
            throw new BadRequestException(
                    "INVALID_IDEMPOTENCY_KEY",
                    "Idempotency-Key must be 1-128 chars containing only letters, digits, '-', '_', '.', or ':'."
            );
        }
        return key;
    }

    private String computeFingerprint(CreateOrderRequest request) {
        ShippingAddressDto addr = request.shippingAddress();
        StringBuilder canonical = new StringBuilder();
        canonical.append("method=").append(request.paymentMethod().name()).append('|');
        canonical.append("card=").append(norm(request.cardLast4())).append('|');
        canonical.append("notes=").append(norm(request.notes())).append('|');
        canonical.append("rcpt=").append(norm(addr.recipient())).append('|');
        canonical.append("l1=").append(norm(addr.line1())).append('|');
        canonical.append("l2=").append(norm(addr.line2())).append('|');
        canonical.append("city=").append(norm(addr.city())).append('|');
        canonical.append("state=").append(norm(addr.state())).append('|');
        canonical.append("zip=").append(norm(addr.postalCode())).append('|');
        canonical.append("cc=").append(norm(addr.country()).toUpperCase(Locale.ROOT)).append('|');

        if (request.items() == null || request.items().isEmpty()) {
            canonical.append("source=CART");
        } else {
            NavigableMap<UUID, Integer> sorted = new TreeMap<>();
            for (DirectOrderItemRequest item : request.items()) {
                sorted.merge(item.productId(), item.quantity(), Integer::sum);
            }
            canonical.append("source=DIRECT:");
            sorted.forEach((id, qty) -> canonical.append(id).append('=').append(qty).append(','));
        }

        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(canonical.toString().getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 algorithm not available", ex);
        }
    }

    private String norm(String value) {
        return value == null ? "" : value.trim();
    }
}

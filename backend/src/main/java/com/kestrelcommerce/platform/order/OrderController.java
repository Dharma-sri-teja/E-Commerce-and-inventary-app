package com.kestrelcommerce.platform.order;

import com.kestrelcommerce.platform.common.PageResponse;
import com.kestrelcommerce.platform.common.SecurityUtils;
import com.kestrelcommerce.platform.order.dto.CancelOrderRequest;
import com.kestrelcommerce.platform.order.dto.CreateOrderRequest;
import com.kestrelcommerce.platform.order.dto.OrderResponse;
import com.kestrelcommerce.platform.order.dto.UpdateOrderStatusRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@Tag(name = "Orders", description = "Idempotent checkout, order tracking, cancellation, and fulfillment")
public class OrderController {

    public static final String IDEMPOTENCY_KEY_HEADER = "Idempotency-Key";
    public static final String IDEMPOTENCY_REPLAYED_HEADER = "Idempotency-Replayed";

    private final OrderPlacementFacade orderPlacementFacade;
    private final OrderService orderService;

    public OrderController(OrderPlacementFacade orderPlacementFacade, OrderService orderService) {
        this.orderPlacementFacade = orderPlacementFacade;
        this.orderService = orderService;
    }

    @PostMapping("/api/v1/orders")
    @Operation(summary = "Place an order idempotently from the cart or explicit items")
    public ResponseEntity<OrderResponse> placeOrder(
            @RequestHeader(value = IDEMPOTENCY_KEY_HEADER) String idempotencyKey,
            @Valid @RequestBody CreateOrderRequest request
    ) {
        OrderPlacementFacade.PlacementResult result = orderPlacementFacade.placeOrder(
                SecurityUtils.getCurrentUserId(),
                idempotencyKey,
                request
        );
        HttpStatus status = result.replayed() ? HttpStatus.OK : HttpStatus.CREATED;
        return ResponseEntity.status(status)
                .header(IDEMPOTENCY_REPLAYED_HEADER, Boolean.toString(result.replayed()))
                .body(result.order());
    }

    @GetMapping("/api/v1/orders")
    @Operation(summary = "List the authenticated customer's orders")
    public ResponseEntity<PageResponse<OrderResponse>> listMyOrders(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        return ResponseEntity.ok(orderService.listCustomerOrders(SecurityUtils.getCurrentUserId(), page, size));
    }

    @GetMapping("/api/v1/orders/{orderId}")
    @Operation(summary = "Get details for an order belonging to the customer (or any order for admins)")
    public ResponseEntity<OrderResponse> getOrder(@PathVariable UUID orderId) {
        return ResponseEntity.ok(orderService.getOrderForCustomer(
                orderId,
                SecurityUtils.getCurrentUserId(),
                SecurityUtils.isAdmin()
        ));
    }

    @PostMapping("/api/v1/orders/{orderId}/cancel")
    @Operation(summary = "Cancel a cancellable order and atomically restore inventory")
    public ResponseEntity<OrderResponse> cancelOrder(
            @PathVariable UUID orderId,
            @Valid @RequestBody(required = false) CancelOrderRequest request
    ) {
        String reason = request != null ? request.reason() : null;
        return ResponseEntity.ok(orderService.cancelOrder(
                orderId,
                SecurityUtils.getCurrentUserId(),
                SecurityUtils.isAdmin(),
                reason
        ));
    }

    @GetMapping("/api/v1/admin/orders")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "List and filter all customer orders")
    public ResponseEntity<PageResponse<OrderResponse>> listAdminOrders(
            @RequestParam(required = false) OrderStatus status,
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return ResponseEntity.ok(orderService.listAdminOrders(status, q, page, size));
    }

    @PatchMapping("/api/v1/admin/orders/{orderId}/status")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Transition order fulfillment status")
    public ResponseEntity<OrderResponse> updateOrderStatus(
            @PathVariable UUID orderId,
            @Valid @RequestBody UpdateOrderStatusRequest request
    ) {
        return ResponseEntity.ok(orderService.updateOrderStatus(
                orderId,
                request.status(),
                SecurityUtils.getCurrentUserId(),
                request.reason()
        ));
    }
}

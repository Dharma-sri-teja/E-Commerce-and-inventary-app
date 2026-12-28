package com.kestrelcommerce.platform.user;

import com.kestrelcommerce.platform.common.BadRequestException;
import com.kestrelcommerce.platform.common.PageResponse;
import com.kestrelcommerce.platform.common.ResourceNotFoundException;
import com.kestrelcommerce.platform.order.OrderRepository;
import com.kestrelcommerce.platform.user.dto.CustomerSummaryResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class AdminUserService {

    private static final Logger log = LoggerFactory.getLogger(AdminUserService.class);

    private final UserRepository userRepository;
    private final OrderRepository orderRepository;

    public AdminUserService(UserRepository userRepository, OrderRepository orderRepository) {
        this.userRepository = userRepository;
        this.orderRepository = orderRepository;
    }

    @Transactional(readOnly = true)
    public PageResponse<CustomerSummaryResponse> listUsers(
            String query,
            UserRole role,
            Boolean active,
            int page,
            int size
    ) {
        String normalizedQuery = (query == null || query.isBlank()) ? null : query.trim();
        Pageable pageable = PageRequest.of(
                Math.max(0, page),
                Math.min(Math.max(1, size), 100),
                Sort.by(Sort.Order.desc("createdAt"))
        );

        Page<User> usersPage = userRepository.searchUsers(normalizedQuery, role, active, pageable);
        List<UUID> userIds = usersPage.getContent().stream().map(User::getId).toList();

        Map<UUID, long[]> orderCounts = new HashMap<>();
        Map<UUID, BigDecimal> orderSpend = new HashMap<>();
        if (!userIds.isEmpty()) {
            for (Object[] row : orderRepository.summarizeByUserIds(userIds)) {
                UUID uid = (UUID) row[0];
                long count = ((Number) row[1]).longValue();
                BigDecimal spend = (BigDecimal) row[2];
                orderCounts.put(uid, new long[]{count});
                orderSpend.put(uid, spend.setScale(2, RoundingMode.HALF_UP));
            }
        }

        return PageResponse.from(usersPage, u -> new CustomerSummaryResponse(
                u.getId(),
                u.getEmail(),
                u.getFullName(),
                u.getRole(),
                u.isActive(),
                orderCounts.containsKey(u.getId()) ? orderCounts.get(u.getId())[0] : 0L,
                orderSpend.getOrDefault(u.getId(), BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP)),
                u.getCreatedAt()
        ));
    }

    @Transactional
    public CustomerSummaryResponse updateStatus(UUID targetUserId, boolean active, UUID actingAdminId) {
        if (targetUserId.equals(actingAdminId) && !active) {
            throw new BadRequestException("SELF_DEACTIVATION_BLOCKED", "You cannot deactivate your own admin account.");
        }
        User user = userRepository.findById(targetUserId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + targetUserId));
        user.setActive(active);
        User saved = userRepository.save(user);
        log.info("user_status_updated targetUserId={} active={} adminId={}", targetUserId, active, actingAdminId);
        return toSummary(saved);
    }

    @Transactional
    public CustomerSummaryResponse updateRole(UUID targetUserId, UserRole role, UUID actingAdminId) {
        if (targetUserId.equals(actingAdminId) && role != UserRole.ADMIN) {
            throw new BadRequestException("SELF_DEMOTION_BLOCKED", "You cannot remove your own ADMIN role.");
        }
        User user = userRepository.findById(targetUserId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + targetUserId));
        user.setRole(role);
        User saved = userRepository.save(user);
        log.info("user_role_updated targetUserId={} role={} adminId={}", targetUserId, role, actingAdminId);
        return toSummary(saved);
    }

    private CustomerSummaryResponse toSummary(User user) {
        long count = 0L;
        BigDecimal spend = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        for (Object[] row : orderRepository.summarizeByUserIds(List.of(user.getId()))) {
            count = ((Number) row[1]).longValue();
            spend = ((BigDecimal) row[2]).setScale(2, RoundingMode.HALF_UP);
        }
        return new CustomerSummaryResponse(
                user.getId(),
                user.getEmail(),
                user.getFullName(),
                user.getRole(),
                user.isActive(),
                count,
                spend,
                user.getCreatedAt()
        );
    }
}

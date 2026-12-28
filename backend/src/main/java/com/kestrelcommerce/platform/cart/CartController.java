package com.kestrelcommerce.platform.cart;

import com.kestrelcommerce.platform.cart.dto.AddCartItemRequest;
import com.kestrelcommerce.platform.cart.dto.CartResponse;
import com.kestrelcommerce.platform.cart.dto.UpdateCartItemRequest;
import com.kestrelcommerce.platform.common.SecurityUtils;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/cart")
@Tag(name = "Shopping Cart", description = "Customer shopping cart operations")
public class CartController {

    private final CartService cartService;

    public CartController(CartService cartService) {
        this.cartService = cartService;
    }

    @GetMapping
    @Operation(summary = "Retrieve the current user's shopping cart")
    public ResponseEntity<CartResponse> getCart() {
        return ResponseEntity.ok(cartService.getCart(SecurityUtils.getCurrentUserId()));
    }

    @PostMapping("/items")
    @Operation(summary = "Add an item to the cart or increment its quantity")
    public ResponseEntity<CartResponse> addItem(@Valid @RequestBody AddCartItemRequest request) {
        return ResponseEntity.ok(cartService.addItem(SecurityUtils.getCurrentUserId(), request));
    }

    @PutMapping("/items/{productId}")
    @Operation(summary = "Set the quantity for a product in the cart")
    public ResponseEntity<CartResponse> updateItem(
            @PathVariable UUID productId,
            @Valid @RequestBody UpdateCartItemRequest request
    ) {
        return ResponseEntity.ok(cartService.updateItemQuantity(SecurityUtils.getCurrentUserId(), productId, request));
    }

    @DeleteMapping("/items/{productId}")
    @Operation(summary = "Remove a product from the cart")
    public ResponseEntity<CartResponse> removeItem(@PathVariable UUID productId) {
        return ResponseEntity.ok(cartService.removeItem(SecurityUtils.getCurrentUserId(), productId));
    }

    @DeleteMapping
    @Operation(summary = "Clear all items from the cart")
    public ResponseEntity<Void> clearCart() {
        cartService.clearCart(SecurityUtils.getCurrentUserId());
        return ResponseEntity.noContent().build();
    }
}

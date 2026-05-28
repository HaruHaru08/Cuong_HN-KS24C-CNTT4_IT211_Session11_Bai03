package com.example.it211_session11_bai03.service;

import com.example.it211_session11_bai03.exception.InsufficientStockException;
import com.example.it211_session11_bai03.exception.InvalidQuantityException;
import com.example.it211_session11_bai03.exception.ProductNotFoundException;
import com.example.it211_session11_bai03.model.CartItem;
import com.example.it211_session11_bai03.model.Product;
import com.example.it211_session11_bai03.model.ShoppingCart;
import com.example.it211_session11_bai03.repository.CartRepository;
import com.example.it211_session11_bai03.repository.ProductRepository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

public class ShoppingCartService {

    private final ProductRepository productRepository;
    private final CartRepository cartRepository;

    public ShoppingCartService(ProductRepository productRepository, CartRepository cartRepository) {
        this.productRepository = productRepository;
        this.cartRepository = cartRepository;
    }

    public ShoppingCart addProductToCart(Long userId, Long productId, int quantity) {
        if (quantity <= 0) {
            throw new InvalidQuantityException("Quantity must be a positive integer");
        }

        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new ProductNotFoundException("Product not found: " + productId));

        if (product.isDeleted()) {
            throw new ProductNotFoundException("Product has been removed: " + productId);
        }

        if (product.getStockQuantity() < quantity) {
            throw new InsufficientStockException(
                    "Insufficient stock for product " + productId
                            + ". Requested: " + quantity
                            + ", Available: " + product.getStockQuantity());
        }

        ShoppingCart cart = cartRepository.findByUserId(userId)
                .orElseGet(() -> new ShoppingCart(userId));

        Optional<CartItem> existingItem = cart.getItems().stream()
                .filter(item -> item.getProductId().equals(productId))
                .findFirst();

        if (existingItem.isPresent()) {
            int newQty = existingItem.get().getQuantity() + quantity;
            if (product.getStockQuantity() < newQty) {
                throw new InsufficientStockException(
                        "Insufficient stock for product " + productId
                                + ". Total requested: " + newQty
                                + ", Available: " + product.getStockQuantity());
            }
            existingItem.get().setQuantity(newQty);
        } else {
            cart.getItems().add(new CartItem(productId, quantity));
        }

        recalculateTotal(cart);
        return cartRepository.save(cart);
    }

    public ShoppingCart updateProductQuantity(Long userId, Long productId, int newQuantity) {
        if (newQuantity <= 0) {
            throw new InvalidQuantityException("Quantity must be a positive integer");
        }

        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new ProductNotFoundException("Product not found: " + productId));

        if (product.isDeleted()) {
            throw new ProductNotFoundException("Product has been removed: " + productId);
        }

        if (product.getStockQuantity() < newQuantity) {
            throw new InsufficientStockException(
                    "Insufficient stock for product " + productId
                            + ". Requested: " + newQuantity
                            + ", Available: " + product.getStockQuantity());
        }

        ShoppingCart cart = cartRepository.findByUserId(userId)
                .orElseThrow(() -> new RuntimeException("Cart not found for user: " + userId));

        CartItem item = cart.getItems().stream()
                .filter(i -> i.getProductId().equals(productId))
                .findFirst()
                .orElseThrow(() -> new ProductNotFoundException("Product not found in cart: " + productId));

        item.setQuantity(newQuantity);
        recalculateTotal(cart);
        return cartRepository.save(cart);
    }

    public ShoppingCart removeProductFromCart(Long userId, Long productId) {
        ShoppingCart cart = cartRepository.findByUserId(userId)
                .orElseThrow(() -> new RuntimeException("Cart not found for user: " + userId));

        boolean removed = cart.getItems().removeIf(item -> item.getProductId().equals(productId));
        if (!removed) {
            throw new ProductNotFoundException("Product not found in cart: " + productId);
        }

        recalculateTotal(cart);
        return cartRepository.save(cart);
    }

    private void recalculateTotal(ShoppingCart cart) {
        BigDecimal total = cart.getItems().stream()
                .map(item -> {
                    Product p = productRepository.findById(item.getProductId()).orElse(null);
                    if (p == null || p.isDeleted()) {
                        return BigDecimal.ZERO;
                    }
                    return p.getPrice().multiply(BigDecimal.valueOf(item.getQuantity()));
                })
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        cart.setTotalPrice(total);
    }
}

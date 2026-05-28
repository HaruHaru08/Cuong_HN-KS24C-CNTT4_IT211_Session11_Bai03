package com.example.it211_session11_bai03.service;

import com.example.it211_session11_bai03.exception.InsufficientStockException;
import com.example.it211_session11_bai03.exception.InvalidQuantityException;
import com.example.it211_session11_bai03.exception.ProductNotFoundException;
import com.example.it211_session11_bai03.model.CartItem;
import com.example.it211_session11_bai03.model.Product;
import com.example.it211_session11_bai03.model.ShoppingCart;
import com.example.it211_session11_bai03.repository.CartRepository;
import com.example.it211_session11_bai03.repository.ProductRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ShoppingCartServiceTest {

    @Mock
    private ProductRepository productRepository;

    @Mock
    private CartRepository cartRepository;

    @Captor
    private ArgumentCaptor<ShoppingCart> cartCaptor;

    private ShoppingCartService shoppingCartService;

    private final Long userId = 1L;
    private final Long productId = 100L;
    private final Long otherProductId = 200L;

    private Product activeProduct;
    private Product otherProduct;
    private Product deletedProduct;
    private Product lowStockProduct;
    private ShoppingCart existingCart;

    @BeforeEach
    void setUp() {
        shoppingCartService = new ShoppingCartService(productRepository, cartRepository);

        activeProduct = new Product(productId, "Laptop", new BigDecimal("15000000"), 10);
        otherProduct = new Product(otherProductId, "Mouse", new BigDecimal("500000"), 100);
        deletedProduct = new Product(999L, "Old Phone", new BigDecimal("5000000"), 0);
        deletedProduct.setDeleted(true);
        lowStockProduct = new Product(productId, "Laptop", new BigDecimal("15000000"), 3);

        existingCart = new ShoppingCart(userId);
        existingCart.getItems().add(new CartItem(productId, 2));
        existingCart.setTotalPrice(new BigDecimal("30000000"));
    }

    // ==================== HAPPY PATHS ====================

    @Test
    @DisplayName("Add new product (different from existing) to cart - success")
    void addProductToCart_NewItem_Success() {
        when(productRepository.findById(otherProductId)).thenReturn(Optional.of(otherProduct));
        when(productRepository.findById(productId)).thenReturn(Optional.of(activeProduct));
        when(cartRepository.findByUserId(userId)).thenReturn(Optional.of(existingCart));
        when(cartRepository.save(any(ShoppingCart.class))).thenAnswer(i -> i.getArgument(0));

        ShoppingCart result = shoppingCartService.addProductToCart(userId, otherProductId, 3);

        verify(productRepository, times(2)).findById(otherProductId);
        verify(productRepository).findById(productId);
        verify(cartRepository).findByUserId(userId);
        verify(cartRepository).save(cartCaptor.capture());

        ShoppingCart savedCart = cartCaptor.getValue();
        assertEquals(2, savedCart.getItems().size());
        assertTrue(savedCart.getItems().stream()
                .anyMatch(item -> item.getProductId().equals(productId) && item.getQuantity() == 2));
        assertTrue(savedCart.getItems().stream()
                .anyMatch(item -> item.getProductId().equals(otherProductId) && item.getQuantity() == 3));
        assertEquals(userId, savedCart.getUserId());
    }

    @Test
    @DisplayName("Add existing product again to increase quantity - success")
    void addProductToCart_ExistingItemIncreasesQuantity_Success() {
        when(productRepository.findById(productId)).thenReturn(Optional.of(activeProduct));
        when(cartRepository.findByUserId(userId)).thenReturn(Optional.of(existingCart));
        when(cartRepository.save(any(ShoppingCart.class))).thenAnswer(i -> i.getArgument(0));

        ShoppingCart result = shoppingCartService.addProductToCart(userId, productId, 3);

        verify(productRepository, times(2)).findById(productId);
        verify(cartRepository).save(cartCaptor.capture());

        ShoppingCart savedCart = cartCaptor.getValue();
        assertEquals(1, savedCart.getItems().size());
        assertEquals(5, savedCart.getItems().get(0).getQuantity());
        assertEquals(new BigDecimal("75000000"), savedCart.getTotalPrice());
    }

    @Test
    @DisplayName("Add product to non-existent cart - auto-creates new cart")
    void addProductToCart_NewCartCreated_Success() {
        when(productRepository.findById(productId)).thenReturn(Optional.of(activeProduct));
        when(cartRepository.findByUserId(userId)).thenReturn(Optional.empty());
        when(cartRepository.save(any(ShoppingCart.class))).thenAnswer(i -> i.getArgument(0));

        ShoppingCart result = shoppingCartService.addProductToCart(userId, productId, 3);

        verify(productRepository, times(2)).findById(productId);
        verify(cartRepository).findByUserId(userId);
        verify(cartRepository).save(cartCaptor.capture());

        ShoppingCart savedCart = cartCaptor.getValue();
        assertEquals(userId, savedCart.getUserId());
        assertEquals(1, savedCart.getItems().size());
        assertEquals(productId, savedCart.getItems().get(0).getProductId());
        assertEquals(3, savedCart.getItems().get(0).getQuantity());
        assertEquals(new BigDecimal("45000000"), savedCart.getTotalPrice());
    }

    @Test
    @DisplayName("Update product quantity - success")
    void updateProductQuantity_Success() {
        when(productRepository.findById(productId)).thenReturn(Optional.of(activeProduct));
        when(cartRepository.findByUserId(userId)).thenReturn(Optional.of(existingCart));
        when(cartRepository.save(any(ShoppingCart.class))).thenAnswer(i -> i.getArgument(0));

        ShoppingCart result = shoppingCartService.updateProductQuantity(userId, productId, 7);

        verify(productRepository, times(2)).findById(productId);
        verify(cartRepository).findByUserId(userId);
        verify(cartRepository).save(cartCaptor.capture());

        ShoppingCart savedCart = cartCaptor.getValue();
        assertEquals(1, savedCart.getItems().size());
        assertEquals(7, savedCart.getItems().get(0).getQuantity());
        assertEquals(new BigDecimal("105000000"), savedCart.getTotalPrice());
    }

    @Test
    @DisplayName("Remove product from cart - success")
    void removeProductFromCart_Success() {
        when(cartRepository.findByUserId(userId)).thenReturn(Optional.of(existingCart));
        when(cartRepository.save(any(ShoppingCart.class))).thenAnswer(i -> i.getArgument(0));

        ShoppingCart result = shoppingCartService.removeProductFromCart(userId, productId);

        verify(cartRepository).findByUserId(userId);
        verify(productRepository, never()).findById(any());
        verify(cartRepository).save(cartCaptor.capture());

        ShoppingCart savedCart = cartCaptor.getValue();
        assertTrue(savedCart.getItems().isEmpty());
        assertEquals(BigDecimal.ZERO, savedCart.getTotalPrice());
    }

    @Test
    @DisplayName("Remove product that was deleted from system - success")
    void removeProductFromCart_ProductDeletedFromSystem_Success() {
        ShoppingCart cartWithDeletedItem = new ShoppingCart(userId);
        cartWithDeletedItem.getItems().add(new CartItem(999L, 1));
        cartWithDeletedItem.setTotalPrice(new BigDecimal("5000000"));

        when(cartRepository.findByUserId(userId)).thenReturn(Optional.of(cartWithDeletedItem));
        when(cartRepository.save(any(ShoppingCart.class))).thenAnswer(i -> i.getArgument(0));

        ShoppingCart result = shoppingCartService.removeProductFromCart(userId, 999L);

        verify(cartRepository).findByUserId(userId);
        verify(cartRepository).save(cartCaptor.capture());

        ShoppingCart savedCart = cartCaptor.getValue();
        assertTrue(savedCart.getItems().isEmpty());
        assertEquals(BigDecimal.ZERO, savedCart.getTotalPrice());
    }

    // ==================== UNHAPPY PATHS ====================

    @Test
    @DisplayName("Add product with non-positive quantity - throws InvalidQuantityException")
    void addProductToCart_InvalidQuantity_ThrowsException() {
        assertThrows(InvalidQuantityException.class,
                () -> shoppingCartService.addProductToCart(userId, productId, 0));
        assertThrows(InvalidQuantityException.class,
                () -> shoppingCartService.addProductToCart(userId, productId, -1));

        verify(productRepository, never()).findById(any());
        verify(cartRepository, never()).findByUserId(any());
        verify(cartRepository, never()).save(any());
    }

    @Test
    @DisplayName("Add non-existent product - throws ProductNotFoundException")
    void addProductToCart_ProductNotFound_ThrowsException() {
        when(productRepository.findById(productId)).thenReturn(Optional.empty());

        assertThrows(ProductNotFoundException.class,
                () -> shoppingCartService.addProductToCart(userId, productId, 3));

        verify(productRepository).findById(productId);
        verify(cartRepository, never()).findByUserId(any());
        verify(cartRepository, never()).save(any());
    }

    @Test
    @DisplayName("Add deleted product - throws ProductNotFoundException")
    void addProductToCart_ProductDeleted_ThrowsException() {
        when(productRepository.findById(999L)).thenReturn(Optional.of(deletedProduct));

        assertThrows(ProductNotFoundException.class,
                () -> shoppingCartService.addProductToCart(userId, 999L, 1));

        verify(productRepository).findById(999L);
        verify(cartRepository, never()).findByUserId(any());
        verify(cartRepository, never()).save(any());
    }

    @Test
    @DisplayName("Add product exceeding stock - throws InsufficientStockException")
    void addProductToCart_InsufficientStock_ThrowsException() {
        when(productRepository.findById(productId)).thenReturn(Optional.of(activeProduct));

        assertThrows(InsufficientStockException.class,
                () -> shoppingCartService.addProductToCart(userId, productId, 15));

        verify(productRepository).findById(productId);
        verify(cartRepository, never()).findByUserId(any());
        verify(cartRepository, never()).save(any());
    }

    @Test
    @DisplayName("Add product where total qty (existing + new) exceeds stock - throws InsufficientStockException")
    void addProductToCart_TotalQuantityExceedsStock_ThrowsException() {
        when(productRepository.findById(productId)).thenReturn(Optional.of(lowStockProduct));
        ShoppingCart cartWithExisting = new ShoppingCart(userId);
        cartWithExisting.getItems().add(new CartItem(productId, 2));
        when(cartRepository.findByUserId(userId)).thenReturn(Optional.of(cartWithExisting));

        assertThrows(InsufficientStockException.class,
                () -> shoppingCartService.addProductToCart(userId, productId, 2));

        verify(productRepository).findById(productId);
        verify(cartRepository).findByUserId(userId);
        verify(cartRepository, never()).save(any());
    }

    @Test
    @DisplayName("Update product quantity exceeding reduced stock (race condition) - throws InsufficientStockException")
    void updateProductQuantity_ExceedsReducedStock_ThrowsException() {
        Product productWithReducedStock = new Product(productId, "Laptop", new BigDecimal("15000000"), 6);
        when(productRepository.findById(productId)).thenReturn(Optional.of(productWithReducedStock));

        assertThrows(InsufficientStockException.class,
                () -> shoppingCartService.updateProductQuantity(userId, productId, 7));

        verify(productRepository).findById(productId);
        verify(cartRepository, never()).findByUserId(any());
        verify(cartRepository, never()).save(any());
    }

    @Test
    @DisplayName("Update quantity of a deleted product - throws ProductNotFoundException")
    void updateProductQuantity_ProductDeleted_ThrowsException() {
        when(productRepository.findById(999L)).thenReturn(Optional.of(deletedProduct));

        assertThrows(ProductNotFoundException.class,
                () -> shoppingCartService.updateProductQuantity(userId, 999L, 3));

        verify(productRepository).findById(999L);
        verify(cartRepository, never()).findByUserId(any());
        verify(cartRepository, never()).save(any());
    }

    @Test
    @DisplayName("Update product quantity with non-positive value - throws InvalidQuantityException")
    void updateProductQuantity_InvalidQuantity_ThrowsException() {
        assertThrows(InvalidQuantityException.class,
                () -> shoppingCartService.updateProductQuantity(userId, productId, 0));
        assertThrows(InvalidQuantityException.class,
                () -> shoppingCartService.updateProductQuantity(userId, productId, -5));

        verify(productRepository, never()).findById(any());
        verify(cartRepository, never()).findByUserId(any());
        verify(cartRepository, never()).save(any());
    }

    @Test
    @DisplayName("Remove item not in cart - throws ProductNotFoundException")
    void removeProductFromCart_ItemNotInCart_ThrowsException() {
        when(cartRepository.findByUserId(userId)).thenReturn(Optional.of(existingCart));

        assertThrows(ProductNotFoundException.class,
                () -> shoppingCartService.removeProductFromCart(userId, 999L));

        verify(cartRepository).findByUserId(userId);
        verify(cartRepository, never()).save(any());
    }

    @Test
    @DisplayName("Remove from non-existent cart - throws RuntimeException")
    void removeProductFromCart_CartNotFound_ThrowsException() {
        when(cartRepository.findByUserId(userId)).thenReturn(Optional.empty());

        assertThrows(RuntimeException.class,
                () -> shoppingCartService.removeProductFromCart(userId, productId));

        verify(cartRepository).findByUserId(userId);
        verify(cartRepository, never()).save(any());
    }
}

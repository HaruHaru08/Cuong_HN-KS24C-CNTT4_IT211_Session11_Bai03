package com.example.it211_session11_bai03.repository;

import com.example.it211_session11_bai03.model.ShoppingCart;

import java.util.Optional;

public interface CartRepository {
    Optional<ShoppingCart> findByUserId(Long userId);
    ShoppingCart save(ShoppingCart cart);
}

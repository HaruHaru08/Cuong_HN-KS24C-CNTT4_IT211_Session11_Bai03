package com.example.it211_session11_bai03.repository;

import com.example.it211_session11_bai03.model.Product;

import java.util.Optional;

public interface ProductRepository {
    Optional<Product> findById(Long id);
    Product save(Product product);
}

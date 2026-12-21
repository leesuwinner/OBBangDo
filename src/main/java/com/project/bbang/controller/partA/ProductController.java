package com.project.bbang.controller.partA;


import com.project.bbang.entity.partA.Bakery;
import com.project.bbang.entity.partA.Category;
import com.project.bbang.entity.partA.Product;
import com.project.bbang.repository.partA.ProductRepository;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
public class ProductController {

    private final ProductRepository productRepository;

    public ProductController(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    @GetMapping("/api/products")
    public List<Product> list() {
        return productRepository.findAll();
    }

    @PostMapping("/api/products")
    public Product create(@RequestBody
    ProductRequest request) {

        return productRepository.save(new Product(request.bakery(), request.category(), request.name(), request.price(), request.description(), request.imageUrl()));


    }

    public record ProductRequest(Bakery bakery, Category category, String name, int price, String description, String imageUrl) {

    }

    @DeleteMapping("/api/products/{id}")
    public void delete(@PathVariable Long id) {
        if (!productRepository.existsById(id)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "상품을 찾을 수 없어요");
        }
        productRepository.deleteById(id);
    }

    @PutMapping("/api/products/{id}")
    public Product update(@PathVariable Long id, @RequestBody ProductUpdateRequest request) {
        Product product = productRepository.findById(id).orElseThrow();
        product.update(request.name(), request.price(), request.description(), request.imageUrl());
        return productRepository.save(product);
    }

    // 관리자 "품절 처리 / 품절 해제"
    @PatchMapping("/api/products/{id}/sold-out")
    public Product changeSoldOut(@PathVariable Long id, @RequestBody SoldOutRequest request) {
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "상품을 찾을 수 없어요"));
        product.changeSoldOut(request.soldOut());
        return productRepository.save(product);
    }

    public record SoldOutRequest(boolean soldOut) {}

    public record ProductUpdateRequest(String name, int price, String description, String imageUrl) {}
}

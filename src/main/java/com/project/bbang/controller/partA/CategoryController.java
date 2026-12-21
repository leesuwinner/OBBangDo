package com.project.bbang.controller.partA;


import com.project.bbang.entity.partA.Category;
import com.project.bbang.repository.partA.CategoryRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
public class CategoryController {

    private final CategoryRepository categoryRepository;

    public CategoryController(CategoryRepository categoryRepository) {
        this.categoryRepository = categoryRepository;
    }

    @GetMapping("/api/categories")
    public List<Category> list() {
        return  categoryRepository.findAll();
    }

    @PostMapping("/api/categories")
    public Category create(@RequestBody CategoryRequest request) {
        if (request.name() == null || request.name().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "카테고리 이름을 입력해 주세요");
        }
        return categoryRepository.save(new Category(request.name()));
    }

    public record CategoryRequest(String name) {
    }

    @DeleteMapping("/api/categories/{id}")
    public void delete(@PathVariable Long id) {
        if (!categoryRepository.existsById(id)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "카테고리를 찾을 수 없어요");
        }
        try {
            categoryRepository.deleteById(id);
        } catch (DataIntegrityViolationException e) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "이 카테고리를 쓰는 상품이 있어 지울 수 없어요");
        }
    }

    @PutMapping("/api/categories/{id}")
    public Category update(@PathVariable Long id ,@RequestBody CategoryRequest request) {       Category category = categoryRepository.findById(id).orElseThrow();
        category.changeName(request.name());
        return categoryRepository.save(category);
    }


}

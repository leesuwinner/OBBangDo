package com.project.bbang.controller.partA;

import com.project.bbang.entity.partA.Bakery;
import com.project.bbang.entity.partA.Category;
import com.project.bbang.repository.partA.BakeryRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
public class BakeryController {

    private final BakeryRepository bakeryRepository;

    public BakeryController(BakeryRepository bakeryRepository) {
        this.bakeryRepository = bakeryRepository;
    }


    @GetMapping("/api/bakeries")
    public List<Bakery> list() {
        return bakeryRepository.findAll();
    }
    @PostMapping("/api/bakeries")
    public Bakery create(@RequestBody BakeryRequest request) {
        return bakeryRepository.save(new Bakery(request.serialNo(), request.name(), request.ownerName(), request.region(), request.description(), request.imageUrl()));
    }


    public record BakeryRequest(String serialNo,String name,String ownerName, String region, String description, String imageUrl ) {}

    @DeleteMapping("/api/bakeries/{id}")
    public void delete(@PathVariable Long id) {
        if (!bakeryRepository.existsById(id)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "빵집을 찾을 수 없어요");
        }
        try {
            bakeryRepository.deleteById(id);
        } catch (DataIntegrityViolationException e) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "이 빵집의 상품이 있어 지울 수 없어요");
        }
    }

    @PutMapping("/api/bakeries/{id}")
    public Bakery update(@PathVariable Long id, @RequestBody BakeryRequest request) {
        Bakery bakery = bakeryRepository.findById(id).orElseThrow();
        bakery.update(request.name(),request.ownerName(),request.region(),request.description(),request.imageUrl());

        return  bakeryRepository.save(bakery);
    }

    public record BakeryUpdateRequest(String name, String ownerName, String region,
                                      String description, String imageUrl) {}
}

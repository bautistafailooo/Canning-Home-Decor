package com.uade.tpo.demo.controllers;

import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.uade.tpo.demo.entity.Category;
import com.uade.tpo.demo.entity.Role;
import com.uade.tpo.demo.entity.User;
import com.uade.tpo.demo.entity.dto.CategoryRequest;
import com.uade.tpo.demo.exceptions.CategoryDuplicateException;
import com.uade.tpo.demo.exceptions.CategoryInUseException;
import com.uade.tpo.demo.exceptions.CategoryNotFoundException;
import com.uade.tpo.demo.service.CategoryService;
import com.uade.tpo.demo.service.CategoryServiceImpl;

import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.RequestBody;

@RestController
@RequestMapping("categories")
public class CategoriesController {

    @Autowired
    private CategoryService categoryService;

    private boolean esAdmin(User user) {
        return user != null && user.getRole() == Role.ADMIN;
    }

    // includeInactive se honra solo si lo pide un administrador, igual que
    // en productos: la tienda nunca ve las categorias dadas de baja.
    @GetMapping
    public ResponseEntity<Page<Category>> getCategories(
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size,
            @RequestParam(required = false, defaultValue = "false") boolean includeInactive,
            @AuthenticationPrincipal User user) {
        boolean verDeBaja = includeInactive && esAdmin(user);
        if (page == null || size == null)
            return ResponseEntity.ok(categoryService.getCategories(PageRequest.of(0, Integer.MAX_VALUE), verDeBaja));
        return ResponseEntity.ok(categoryService.getCategories(PageRequest.of(page, size), verDeBaja));
    }

    @GetMapping("/{categoryId}")
    public ResponseEntity<Category> getCategoryById(@PathVariable Long categoryId) {
        Optional<Category> result = categoryService.getCategoryById(categoryId);
        if (result.isPresent())
            return ResponseEntity.ok(result.get());

        return ResponseEntity.noContent().build();
    }

    @PostMapping
    public ResponseEntity<Object> createCategory(@RequestBody CategoryRequest categoryRequest)
            throws CategoryDuplicateException {
        Category result = categoryService.createCategory(categoryRequest.getDescription());
        return ResponseEntity.created(URI.create("/categories/" + result.getId())).body(result);
    }

    @PutMapping("/{categoryId}")
    public ResponseEntity<Category> updateCategory(@PathVariable Long categoryId,
            @RequestBody CategoryRequest categoryRequest)
            throws CategoryDuplicateException, CategoryNotFoundException {
        Category result = categoryService.updateCategory(categoryId, categoryRequest.getDescription());
        return ResponseEntity.ok(result);
    }

    // Baja logica: la categoria queda en la base con active en false.
    @DeleteMapping("/{categoryId}")
    public ResponseEntity<Object> deleteCategory(@PathVariable Long categoryId)
            throws CategoryNotFoundException, CategoryInUseException {
        categoryService.deleteCategory(categoryId);
        return ResponseEntity.noContent().build();
    }

    // Vuelve a activar una categoria dada de baja.
    @PatchMapping("/{categoryId}/active")
    public ResponseEntity<Category> setActive(
            @PathVariable Long categoryId,
            @RequestParam boolean active) throws CategoryNotFoundException {
        return ResponseEntity.ok(categoryService.setActive(categoryId, active));
    }
}

package com.campus.lostfound.service;

import com.campus.lostfound.dto.CategoryDto;
import com.campus.lostfound.entity.Category;
import com.campus.lostfound.exception.BadRequestException;
import com.campus.lostfound.exception.ResourceNotFoundException;
import com.campus.lostfound.repository.CategoryRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;

@Service
public class CategoryService {

    private final CategoryRepository categoryRepository;

    public CategoryService(CategoryRepository categoryRepository) {
        this.categoryRepository = categoryRepository;
    }

    @Transactional(readOnly = true)
    public List<Category> getActiveCategories() {
        return categoryRepository.findByActiveTrueOrderByDisplayOrderAscNameAsc();
    }

    @Transactional(readOnly = true)
    public List<Category> getAllCategories() {
        return categoryRepository.findAllByOrderByDisplayOrderAscNameAsc();
    }

    @Transactional(readOnly = true)
    public Category getById(Long id) {
        return categoryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Category not found with ID: " + id));
    }

    @Transactional
    public Category createCategory(CategoryDto dto) {
        String cleanName = dto.getName().trim();
        if (categoryRepository.existsByNameIgnoreCase(cleanName)) {
            throw new BadRequestException("A category with name '" + cleanName + "' already exists.");
        }
        Category category = new Category();
        category.setName(cleanName);
        category.setSlug(toSlug(cleanName));
        category.setIconClass(dto.getIconClass() != null && !dto.getIconClass().isBlank() ? dto.getIconClass().trim() : "bi-box-seam");
        category.setDescription(dto.getDescription());
        category.setColorAccent(dto.getColorAccent() != null && !dto.getColorAccent().isBlank() ? dto.getColorAccent() : "#06b6d4");
        category.setDefaultImage("/images/items/other-items.svg");
        category.setDisplayOrder(dto.getDisplayOrder());
        category.setActive(true);
        return categoryRepository.save(category);
    }

    @Transactional
    public Category toggleActive(Long id) {
        Category category = getById(id);
        category.setActive(!category.isActive());
        return categoryRepository.save(category);
    }

    @Transactional
    public Category updateCategory(Long id, CategoryDto dto) {
        Category category = getById(id);
        String cleanName = dto.getName().trim();
        categoryRepository.findByNameIgnoreCase(cleanName).ifPresent(existing -> {
            if (!existing.getId().equals(id)) {
                throw new BadRequestException("Another category already uses the name '" + cleanName + "'.");
            }
        });
        category.setName(cleanName);
        category.setSlug(toSlug(cleanName));
        category.setIconClass(dto.getIconClass());
        category.setDescription(dto.getDescription());
        category.setColorAccent(dto.getColorAccent());
        category.setDisplayOrder(dto.getDisplayOrder());
        return categoryRepository.save(category);
    }

    private String toSlug(String input) {
        return input.toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("(^-|-$)", "");
    }
}

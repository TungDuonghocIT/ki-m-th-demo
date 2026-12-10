package com.bookshop.service;

import com.bookshop.entity.Category;
import com.bookshop.repository.BookRepository;
import com.bookshop.repository.CategoryRepository;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Business service for managing book categories.
 */
@Service
public class CategoryService {

    private final CategoryRepository categoryRepository;
    private final BookRepository bookRepository;

    public CategoryService(CategoryRepository categoryRepository, BookRepository bookRepository) {
        this.categoryRepository = categoryRepository;
        this.bookRepository = bookRepository;
    }

    public List<Category> findAll() {
        return categoryRepository.findAllByOrderByIdAsc();
    }

    public Category findById(Long id) {
        if (id == null) {
            throw new IllegalArgumentException("Danh mục không tồn tại: null");
        }
        return categoryRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Danh mục không tồn tại: " + id));
    }

    public Category saveCategory(Category category) {
        if (category == null || category.getName() == null || category.getName().trim().isEmpty()) {
            throw new IllegalArgumentException("Tên danh mục không được để trống!");
        }
        category.setName(category.getName().trim());
        if (category.getDescription() != null) {
            category.setDescription(category.getDescription().trim());
        }
        return categoryRepository.save(category);
    }

    public void deleteCategory(Long id) {
        Category category = findById(id);
        if (bookRepository.countByCategoryId(category.getId()) > 0) {
            throw new IllegalStateException("Không thể xóa danh mục đang có sách!");
        }
        categoryRepository.delete(category);
    }
}

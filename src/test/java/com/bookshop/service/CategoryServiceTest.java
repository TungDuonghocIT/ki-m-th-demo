package com.bookshop.service;

import com.bookshop.entity.Category;
import com.bookshop.repository.BookRepository;
import com.bookshop.repository.CategoryRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CategoryServiceTest {

    @Mock
    private CategoryRepository categoryRepository;
    @Mock
    private BookRepository bookRepository;
    @InjectMocks
    private CategoryService categoryService;

    @Test
    void trimsCategoryFieldsBeforeSaving() {
        Category category = new Category("  Fiction  ", "  Novels  ");
        when(categoryRepository.save(category)).thenReturn(category);

        assertSame(category, categoryService.saveCategory(category));
        assertEquals("Fiction", category.getName());
        assertEquals("Novels", category.getDescription());
    }

    @Test
    void rejectsBlankCategoryNames() {
        assertThrows(IllegalArgumentException.class, () -> categoryService.saveCategory(null));
        assertThrows(IllegalArgumentException.class, () -> categoryService.saveCategory(new Category(" ", null)));
        verify(categoryRepository, never()).save(any(Category.class));
    }

    @Test
    void deletesOnlyCategoriesWithoutBooks() {
        Category category = new Category("Fiction", null);
        category.setId(9L);
        when(categoryRepository.findById(9L)).thenReturn(Optional.of(category));
        when(bookRepository.countByCategoryId(9L)).thenReturn(0L);

        categoryService.deleteCategory(9L);
        verify(categoryRepository).delete(category);

        when(bookRepository.countByCategoryId(9L)).thenReturn(1L);
        assertThrows(IllegalStateException.class, () -> categoryService.deleteCategory(9L));
        verify(categoryRepository, times(1)).delete(category);
    }

    @Test
    void reportsMissingCategoryIds() {
        assertThrows(IllegalArgumentException.class, () -> categoryService.findById(null));
        when(categoryRepository.findById(99L)).thenReturn(Optional.empty());
        assertThrows(IllegalArgumentException.class, () -> categoryService.findById(99L));
    }
}

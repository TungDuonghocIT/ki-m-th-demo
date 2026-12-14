package com.bookshop.controller;

import com.bookshop.entity.Book;
import com.bookshop.entity.Category;
import com.bookshop.service.BookService;
import com.bookshop.service.CategoryService;
import org.junit.jupiter.api.Test;
import org.springframework.ui.ExtendedModelMap;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class HomeControllerTest {

    private final BookService bookService = mock(BookService.class);
    private final CategoryService categoryService = mock(CategoryService.class);
    private final HomeController controller = new HomeController(bookService, categoryService);

    @Test
    void homeShowsLatestBooksAndOnlyCategoriesWithBooks() {
        Category populated = new Category("Fiction", null);
        populated.setId(1L);
        Category empty = new Category("Unused", null);
        empty.setId(2L);
        List<Book> latest = List.of(new Book());
        when(bookService.findLatest8()).thenReturn(latest);
        when(categoryService.findAll()).thenReturn(List.of(populated, empty));
        when(bookService.findTop5ByCategory(1L)).thenReturn(List.of(new Book()));
        when(bookService.findTop5ByCategory(2L)).thenReturn(List.of());
        ExtendedModelMap model = new ExtendedModelMap();

        assertEquals("pages/home", controller.home(model));
        assertSame(latest, model.get("latestBooks"));
        assertEquals(1, ((java.util.Map<?, ?>) model.get("categorySections")).size());
        verify(bookService).findTop5ByCategory(1L);
        verify(bookService).findTop5ByCategory(2L);
    }

    @Test
    void searchPreservesKeywordAndDelegatesNormalizedSearch() {
        List<Book> results = List.of(new Book());
        when(bookService.searchBooks("novel")).thenReturn(results);
        ExtendedModelMap model = new ExtendedModelMap();

        assertEquals("pages/search", controller.search("novel", model));
        assertEquals("novel", model.get("keyword"));
        assertSame(results, model.get("books"));

        assertEquals("pages/search", controller.search(null, new ExtendedModelMap()));
        verify(bookService).searchBooks(null);
    }

    @Test
    void categoryPageLoadsBooksForTheResolvedCategory() {
        Category category = new Category("Fiction", null);
        category.setId(8L);
        List<Book> books = List.of(new Book());
        when(categoryService.findById(8L)).thenReturn(category);
        when(bookService.findByCategory(8L)).thenReturn(books);
        ExtendedModelMap model = new ExtendedModelMap();

        assertEquals("pages/category", controller.category(8L, model));
        assertSame(category, model.get("category"));
        assertSame(books, model.get("books"));
    }
}

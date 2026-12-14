package com.bookshop.controller;

import com.bookshop.entity.Book;
import com.bookshop.service.BookService;
import org.junit.jupiter.api.Test;
import org.springframework.ui.ExtendedModelMap;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class BookControllerTest {

    private final BookService bookService = mock(BookService.class);
    private final BookController controller = new BookController(bookService);

    @Test
    void bookDetailLoadsBookAndRelatedRecommendations() {
        Book book = new Book();
        List<Book> relatedBooks = List.of(new Book());
        when(bookService.findById(12L)).thenReturn(book);
        when(bookService.findRelatedBooks(book)).thenReturn(relatedBooks);
        ExtendedModelMap model = new ExtendedModelMap();

        assertEquals("pages/book-detail", controller.bookDetail(12L, model));
        assertSame(book, model.get("book"));
        assertSame(relatedBooks, model.get("relatedBooks"));
    }
}

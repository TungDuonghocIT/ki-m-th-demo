package com.bookshop.service;

import com.bookshop.entity.Book;
import com.bookshop.entity.Category;
import com.bookshop.repository.BookRepository;
import com.bookshop.repository.CategoryRepository;
import com.bookshop.repository.OrderItemRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BookServiceTest {

    @Mock
    private BookRepository bookRepository;
    @Mock
    private CategoryRepository categoryRepository;
    @Mock
    private OrderItemRepository orderItemRepository;
    @InjectMocks
    private BookService bookService;

    @Test
    void delegatesBrowseSearchAndPaginationQueries() {
        List<Book> books = List.of(new Book());
        when(bookRepository.searchByTitleOrAuthor("clean code")).thenReturn(books);
        when(bookRepository.findAllByOrderByIdDesc()).thenReturn(books);
        Page<Book> page = new PageImpl<>(books);
        when(bookRepository.findAllByOrderByIdAsc(PageRequest.of(0, 5))).thenReturn(page);

        assertSame(books, bookService.searchBooks(" clean code "));
        assertSame(books, bookService.searchBooks(" "));
        assertSame(page, bookService.findAllPaginated(-1, 0));
        assertEquals(0, bookService.findLatest8().size());

        verify(bookRepository).findAllByOrderByIdAsc(PageRequest.of(0, 5));
        verify(bookRepository).findTop8ByOrderByIdDesc();
    }

    @Test
    void looksUpBooksAndRelatedBooksSafely() {
        Book book = book(3L);
        Category category = new Category("Fiction", null);
        category.setId(7L);
        book.setCategory(category);
        when(bookRepository.findById(3L)).thenReturn(Optional.of(book));
        when(bookRepository.findByCategoryIdAndIdNot(7L, 3L)).thenReturn(List.of(new Book()));

        assertSame(book, bookService.findById(3L));
        assertEquals(1, bookService.findRelatedBooks(book).size());
        assertTrue(bookService.findRelatedBooks(new Book()).isEmpty());
        assertThrows(IllegalArgumentException.class, () -> bookService.findById(null));
        assertThrows(IllegalArgumentException.class, () -> bookService.findById(99L));
    }

    @Test
    void savesValidatedBookAndTrimsTextFields() {
        Category category = new Category("Fiction", null);
        when(categoryRepository.findById(7L)).thenReturn(Optional.of(category));
        when(bookRepository.save(any(Book.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Book saved = bookService.saveBook(null, "  Clean Code  ", "  R. Martin ", 7L,
                25.0, 4, "  A guide  ", null, null);

        assertEquals("Clean Code", saved.getTitle());
        assertEquals("R. Martin", saved.getAuthor());
        assertEquals("A guide", saved.getDescription());
        assertSame(category, saved.getCategory());
        assertNull(saved.getImageUrl());
        verify(bookRepository).save(saved);
    }

    @Test
    void rejectsInvalidBookFieldsAndUnsupportedImageTypes() {
        assertThrows(IllegalArgumentException.class,
                () -> bookService.saveBook(null, "x", "Author", 1L, 1.0, 1, null, null, null));
        assertThrows(IllegalArgumentException.class,
                () -> bookService.saveBook(null, "Title", "Author", null, 1.0, 1, null, null, null));
        assertThrows(IllegalArgumentException.class,
                () -> bookService.saveBook(null, "Title", "Author", 1L, 1.0, 1, null, null, null));
        when(categoryRepository.findById(1L)).thenReturn(Optional.of(new Category("Fiction", null)));
        assertThrows(IllegalArgumentException.class,
                () -> bookService.saveBook(null, "Title", "Author", 1L, 0.0, 1, null, null, null));
        assertThrows(IllegalArgumentException.class,
                () -> bookService.saveBook(null, "Title", "Author", 1L, 1.0, -1, null, null, null));
        assertThrows(IllegalArgumentException.class, () -> bookService.validateImageExtension("cover.gif"));
        assertDoesNotThrow(() -> bookService.validateImageExtension("COVER.PNG"));
    }

    @Test
    void refusesToDeleteBooksThatHaveBeenOrdered() {
        Book book = book(8L);
        when(bookRepository.findById(8L)).thenReturn(Optional.of(book));
        when(orderItemRepository.existsByBookId(8L)).thenReturn(true);

        assertThrows(IllegalStateException.class, () -> bookService.deleteBook(8L));
        verify(bookRepository, never()).delete(any(Book.class));
    }

    private Book book(Long id) {
        Book book = new Book("Sample Book", "Sample Author", null, 10.0, null, 5, null);
        book.setId(id);
        return book;
    }
}

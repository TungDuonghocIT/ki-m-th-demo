package com.bookshop.controller;

import com.bookshop.entity.Book;
import com.bookshop.service.BookService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.util.List;

/**
 * Controller for viewing book details and related recommendations (UC-06).
 */
@Controller
public class BookController {

    private final BookService bookService;

    public BookController(BookService bookService) {
        this.bookService = bookService;
    }

    @GetMapping("/book/{id}")
    public String bookDetail(@PathVariable Long id, Model model) {
        Book book = bookService.findById(id);
        List<Book> relatedBooks = bookService.findRelatedBooks(book);

        model.addAttribute("book", book);
        model.addAttribute("relatedBooks", relatedBooks);
        return "pages/book-detail";
    }
}

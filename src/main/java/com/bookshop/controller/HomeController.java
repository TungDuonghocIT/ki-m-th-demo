package com.bookshop.controller;

import com.bookshop.entity.Book;
import com.bookshop.entity.Category;
import com.bookshop.service.BookService;
import com.bookshop.service.CategoryService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Controller handling homepage, category filtering, and book search (UC-04, UC-05).
 */
@Controller
public class HomeController {

    private final BookService bookService;
    private final CategoryService categoryService;

    public HomeController(BookService bookService, CategoryService categoryService) {
        this.bookService = bookService;
        this.categoryService = categoryService;
    }

    @GetMapping("/")
    public String home(Model model) {
        List<Book> latestBooks = bookService.findLatest8();
        List<Category> categories = categoryService.findAll();

        Map<Category, List<Book>> categorySections = new LinkedHashMap<>();
        for (Category category : categories) {
            List<Book> booksInCat = bookService.findTop5ByCategory(category.getId());
            if (!booksInCat.isEmpty()) {
                categorySections.put(category, booksInCat);
            }
        }

        model.addAttribute("latestBooks", latestBooks);
        model.addAttribute("categorySections", categorySections);
        return "pages/home";
    }

    @GetMapping("/category/{id}")
    public String category(@PathVariable Long id, Model model) {
        Category category = categoryService.findById(id);
        List<Book> books = bookService.findByCategory(category.getId());

        model.addAttribute("category", category);
        model.addAttribute("books", books);
        return "pages/category";
    }

    @GetMapping("/search")
    public String search(@RequestParam(required = false) String keyword, Model model) {
        List<Book> books = bookService.searchBooks(keyword);
        String cleanKeyword = keyword != null ? keyword : "";

        model.addAttribute("keyword", cleanKeyword);
        model.addAttribute("books", books);
        return "pages/search";
    }
}

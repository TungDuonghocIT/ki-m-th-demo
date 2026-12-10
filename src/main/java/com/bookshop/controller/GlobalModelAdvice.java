package com.bookshop.controller;

import com.bookshop.dto.CartItem;
import com.bookshop.entity.Category;
import com.bookshop.service.CartService;
import com.bookshop.service.CategoryService;
import jakarta.servlet.http.HttpSession;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

import java.util.List;

/**
 * Provides shared header navigation categories and cart badge count across views.
 */
@ControllerAdvice
public class GlobalModelAdvice {

    private final CategoryService categoryService;
    private final CartService cartService;

    public GlobalModelAdvice(CategoryService categoryService, CartService cartService) {
        this.categoryService = categoryService;
        this.cartService = cartService;
    }

    @ModelAttribute("navCategories")
    public List<Category> navCategories() {
        return categoryService.findAll();
    }

    @ModelAttribute("cartCount")
    @SuppressWarnings("unchecked")
    public int cartCount(HttpSession session) {
        if (session == null) {
            return 0;
        }
        List<CartItem> cart = (List<CartItem>) session.getAttribute("cart");
        return cartService.calculateTotalCount(cart);
    }
}

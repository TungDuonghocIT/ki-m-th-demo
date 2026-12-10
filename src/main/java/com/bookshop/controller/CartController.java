package com.bookshop.controller;

import com.bookshop.dto.CartItem;
import com.bookshop.entity.Book;
import com.bookshop.service.BookService;
import com.bookshop.service.CartService;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.ArrayList;
import java.util.List;

/**
 * Controller for session-based shopping cart operations (UC-07).
 */
@Controller
@RequestMapping("/cart")
public class CartController {

    private final CartService cartService;
    private final BookService bookService;

    public CartController(CartService cartService, BookService bookService) {
        this.cartService = cartService;
        this.bookService = bookService;
    }

    @GetMapping
    public String viewCart(HttpSession session, Model model) {
        List<CartItem> cart = getOrCreateCart(session);
        model.addAttribute("cartItems", cart);
        model.addAttribute("cartTotal", cartService.calculateTotal(cart));
        return "pages/cart";
    }

    @PostMapping("/add")
    public String addToCart(@RequestParam Long bookId,
                            @RequestParam(defaultValue = "1") Integer quantity,
                            HttpSession session,
                            RedirectAttributes redirectAttributes) {
        try {
            Book book = bookService.findById(bookId);
            List<CartItem> cart = getOrCreateCart(session);
            boolean capped = cartService.addToCart(cart, book, quantity != null ? quantity : 1);
            session.setAttribute("cart", cart);
            if (capped) {
                redirectAttributes.addFlashAttribute("warning",
                        "Số lượng sách '" + book.getTitle() + "' đã được giới hạn theo tồn kho (" + book.getQuantity() + " cuốn).");
            }
        } catch (IllegalArgumentException | IllegalStateException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/cart";
    }

    @PostMapping("/update")
    public String updateCart(@RequestParam Long bookId,
                             @RequestParam Integer quantity,
                             HttpSession session,
                             RedirectAttributes redirectAttributes) {
        List<CartItem> cart = getOrCreateCart(session);
        Book book = bookService.findById(bookId);
        boolean capped = cartService.updateQuantity(cart, bookId, quantity != null ? quantity : 0, book.getQuantity());
        session.setAttribute("cart", cart);
        if (capped) {
            redirectAttributes.addFlashAttribute("warning",
                    "Số lượng tối đa có thể đặt cho '" + book.getTitle() + "' là " + book.getQuantity() + " cuốn.");
        }
        return "redirect:/cart";
    }

    @GetMapping("/remove/{bookId}")
    public String removeItemGet(@PathVariable Long bookId, HttpSession session) {
        List<CartItem> cart = getOrCreateCart(session);
        cartService.removeItem(cart, bookId);
        session.setAttribute("cart", cart);
        return "redirect:/cart";
    }

    @PostMapping("/remove")
    public String removeItemPost(@RequestParam Long bookId, HttpSession session) {
        return removeItemGet(bookId, session);
    }

    @GetMapping("/clear")
    public String clearCartGet(HttpSession session) {
        List<CartItem> cart = getOrCreateCart(session);
        cartService.clearCart(cart);
        session.setAttribute("cart", cart);
        return "redirect:/cart";
    }

    @PostMapping("/clear")
    public String clearCartPost(HttpSession session) {
        return clearCartGet(session);
    }

    @SuppressWarnings("unchecked")
    private List<CartItem> getOrCreateCart(HttpSession session) {
        List<CartItem> cart = (List<CartItem>) session.getAttribute("cart");
        if (cart == null) {
            cart = new ArrayList<>();
            session.setAttribute("cart", cart);
        }
        return cart;
    }
}

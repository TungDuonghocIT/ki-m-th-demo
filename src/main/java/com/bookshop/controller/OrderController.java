package com.bookshop.controller;

import com.bookshop.dto.CartItem;
import com.bookshop.entity.Order;
import com.bookshop.entity.User;
import com.bookshop.service.CartService;
import com.bookshop.service.OrderService;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Controller for checkout, order placement, order history, and order detail (UC-08, UC-09).
 */
@Controller
@RequestMapping("/order")
public class OrderController {

    private final OrderService orderService;
    private final CartService cartService;

    public OrderController(OrderService orderService, CartService cartService) {
        this.orderService = orderService;
        this.cartService = cartService;
    }

    @GetMapping("/checkout")
    @SuppressWarnings("unchecked")
    public String showCheckout(HttpSession session, Model model) {
        User loggedUser = (User) session.getAttribute("loggedUser");
        if (loggedUser == null) {
            return "redirect:/auth/login";
        }
        List<CartItem> cart = (List<CartItem>) session.getAttribute("cart");
        if (cart == null || cart.isEmpty()) {
            return "redirect:/cart";
        }

        model.addAttribute("cartItems", cart);
        model.addAttribute("cartTotal", cartService.calculateTotal(cart));
        model.addAttribute("fullname", loggedUser.getFullname());
        model.addAttribute("phone", loggedUser.getPhone());
        model.addAttribute("address", loggedUser.getAddress());
        return "pages/checkout";
    }

    @PostMapping("/checkout")
    @SuppressWarnings("unchecked")
    public String processCheckout(@RequestParam(required = false) String fullname,
                                  @RequestParam(required = false) String phone,
                                  @RequestParam(required = false) String address,
                                  HttpSession session,
                                  Model model) {
        User loggedUser = (User) session.getAttribute("loggedUser");
        if (loggedUser == null) {
            return "redirect:/auth/login";
        }
        List<CartItem> cart = (List<CartItem>) session.getAttribute("cart");
        if (cart == null || cart.isEmpty()) {
            return "redirect:/cart";
        }

        try {
            Order order = orderService.createOrder(loggedUser, cart, fullname, phone, address);
            cartService.clearCart(cart);
            session.setAttribute("cart", cart);
            return "redirect:/order/" + order.getId();
        } catch (IllegalArgumentException | IllegalStateException ex) {
            model.addAttribute("error", ex.getMessage());
            model.addAttribute("cartItems", cart);
            model.addAttribute("cartTotal", cartService.calculateTotal(cart));
            model.addAttribute("fullname", fullname);
            model.addAttribute("phone", phone);
            model.addAttribute("address", address);
            return "pages/checkout";
        }
    }

    @GetMapping("/history")
    public String orderHistory(HttpSession session, Model model) {
        User loggedUser = (User) session.getAttribute("loggedUser");
        if (loggedUser == null) {
            return "redirect:/auth/login";
        }
        List<Order> orders = orderService.findByUserId(loggedUser.getId());
        model.addAttribute("orders", orders);
        return "pages/order-history";
    }

    @GetMapping("/{id}")
    public String orderDetail(@PathVariable Long id, HttpSession session, Model model) {
        User loggedUser = (User) session.getAttribute("loggedUser");
        if (loggedUser == null) {
            return "redirect:/auth/login";
        }
        try {
            Order order = orderService.getOrderForUser(id, loggedUser);
            model.addAttribute("order", order);
            return "pages/order-detail";
        } catch (SecurityException ex) {
            return "redirect:/";
        }
    }
}

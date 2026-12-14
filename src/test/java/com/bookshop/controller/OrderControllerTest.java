package com.bookshop.controller;

import com.bookshop.dto.CartItem;
import com.bookshop.entity.Order;
import com.bookshop.entity.User;
import com.bookshop.service.CartService;
import com.bookshop.service.OrderService;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.ui.ExtendedModelMap;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class OrderControllerTest {

    private final OrderService orderService = mock(OrderService.class);
    private final CartService cartService = mock(CartService.class);
    private final OrderController controller = new OrderController(orderService, cartService);

    @Test
    void checkoutRequiresLoginAndANonEmptyCart() {
        MockHttpSession session = new MockHttpSession();
        assertEquals("redirect:/auth/login", controller.showCheckout(session, new ExtendedModelMap()));

        session.setAttribute("loggedUser", new User());
        assertEquals("redirect:/cart", controller.showCheckout(session, new ExtendedModelMap()));
    }

    @Test
    void checkoutShowsShippingDetailsAndSuccessfulOrderClearsCart() {
        User user = user(4L);
        List<CartItem> cart = new ArrayList<>(List.of(new CartItem(1L, "Book", "Author", null, 12.0, 2, 5)));
        MockHttpSession session = new MockHttpSession();
        session.setAttribute("loggedUser", user);
        session.setAttribute("cart", cart);
        when(cartService.calculateTotal(cart)).thenReturn(24.0);
        ExtendedModelMap model = new ExtendedModelMap();

        assertEquals("pages/checkout", controller.showCheckout(session, model));
        assertEquals("Reader", model.get("fullname"));
        assertEquals(24.0, model.get("cartTotal"));

        Order order = new Order();
        order.setId(55L);
        when(orderService.createOrder(user, cart, "Reader", "0123456789", "Hanoi")).thenReturn(order);
        assertEquals("redirect:/order/55",
                controller.processCheckout("Reader", "0123456789", "Hanoi", session, model));
        verify(cartService).clearCart(cart);
        assertSame(cart, session.getAttribute("cart"));
    }

    @Test
    void checkoutValidationErrorsKeepCartAndShowErrorView() {
        User user = user(4L);
        List<CartItem> cart = new ArrayList<>(List.of(new CartItem(1L, "Book", "Author", null, 12.0, 2, 5)));
        MockHttpSession session = new MockHttpSession();
        session.setAttribute("loggedUser", user);
        session.setAttribute("cart", cart);
        when(orderService.createOrder(eq(user), eq(cart), any(), any(), any()))
                .thenThrow(new IllegalArgumentException("Invalid address"));
        when(cartService.calculateTotal(cart)).thenReturn(24.0);
        ExtendedModelMap model = new ExtendedModelMap();

        assertEquals("pages/checkout",
                controller.processCheckout("Reader", "0123456789", " ", session, model));
        assertEquals("Invalid address", model.get("error"));
        assertSame(cart, model.get("cartItems"));
    }

    @Test
    void orderHistoryAndDetailAreScopedToTheLoggedInUser() {
        MockHttpSession session = new MockHttpSession();
        assertEquals("redirect:/auth/login", controller.orderHistory(session, new ExtendedModelMap()));
        assertEquals("redirect:/auth/login", controller.orderDetail(3L, session, new ExtendedModelMap()));

        User user = user(4L);
        session.setAttribute("loggedUser", user);
        Order order = new Order();
        when(orderService.getOrderForUser(3L, user)).thenReturn(order);
        assertEquals("pages/order-detail", controller.orderDetail(3L, session, new ExtendedModelMap()));

        when(orderService.getOrderForUser(9L, user)).thenThrow(new SecurityException());
        assertEquals("redirect:/", controller.orderDetail(9L, session, new ExtendedModelMap()));
    }

    private User user(Long id) {
        User user = new User("reader", "encoded", "Reader", null, "0123456789", "Hanoi", "USER");
        user.setId(id);
        return user;
    }
}

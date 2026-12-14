package com.bookshop.controller;

import com.bookshop.dto.CartItem;
import com.bookshop.entity.Book;
import com.bookshop.service.BookService;
import com.bookshop.service.CartService;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.ui.ExtendedModelMap;
import org.springframework.web.servlet.mvc.support.RedirectAttributesModelMap;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class CartControllerTest {

    private final CartService cartService = new CartService();
    private final BookService bookService = mock(BookService.class);
    private final CartController controller = new CartController(cartService, bookService);

    @Test
    void viewingCartInitializesSessionAndCalculatesTotal() {
        MockHttpSession session = new MockHttpSession();
        ExtendedModelMap model = new ExtendedModelMap();

        assertEquals("pages/cart", controller.viewCart(session, model));
        assertSame(session.getAttribute("cart"), model.get("cartItems"));
        assertEquals(0.0, model.get("cartTotal"));
    }

    @Test
    void addingBookPersistsCartAndShowsStockWarningWhenCapped() {
        MockHttpSession session = new MockHttpSession();
        RedirectAttributesModelMap flash = new RedirectAttributesModelMap();
        Book book = new Book("Book", "Author", null, 10.0, null, 2, null);
        book.setId(3L);
        when(bookService.findById(3L)).thenReturn(book);

        assertEquals("redirect:/cart", controller.addToCart(3L, 4, session, flash));
        List<?> cart = (List<?>) session.getAttribute("cart");
        assertEquals(2, ((CartItem) cart.get(0)).getQuantity());
        assertTrue(flash.getFlashAttributes().containsKey("warning"));
    }

    @Test
    void addErrorsAreReturnedAsFlashMessagesAndCartCanBeRemovedOrCleared() {
        MockHttpSession session = new MockHttpSession();
        RedirectAttributesModelMap flash = new RedirectAttributesModelMap();
        when(bookService.findById(99L)).thenThrow(new IllegalArgumentException("Book not found"));

        assertEquals("redirect:/cart", controller.addToCart(99L, 1, session, flash));
        assertEquals("Book not found", flash.getFlashAttributes().get("error"));

        List<CartItem> cart = new ArrayList<>(List.of(new CartItem(3L, "Book", "Author", null, 10.0, 1, 2)));
        session.setAttribute("cart", cart);
        assertEquals("redirect:/cart", controller.removeItemPost(3L, session));
        assertTrue(cart.isEmpty());
        cart.add(new CartItem(4L, "Other", "Author", null, 5.0, 1, 2));
        assertEquals("redirect:/cart", controller.clearCartPost(session));
        assertTrue(cart.isEmpty());
    }
}

package com.bookshop.service;

import com.bookshop.dto.CartItem;
import com.bookshop.entity.Book;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class CartServiceTest {

    private final CartService cartService = new CartService();

    @Test
    void addsItemAndCapsQuantityAtAvailableStock() {
        List<CartItem> cart = new ArrayList<>();
        Book book = book(1L, 3, 12.5);

        assertTrue(cartService.addToCart(cart, book, 5));

        assertEquals(1, cart.size());
        assertEquals(3, cart.get(0).getQuantity());
        assertEquals(3, cart.get(0).getMaxStock());
        assertEquals(37.5, cartService.calculateTotal(cart));
        assertEquals(3, cartService.calculateTotalCount(cart));
    }

    @Test
    void mergesExistingItemAndRefreshesPriceAndStock() {
        List<CartItem> cart = new ArrayList<>(List.of(
                new CartItem(1L, "Old title", "Author", null, 10.0, 2, 5)));

        assertTrue(cartService.addToCart(cart, book(1L, 4, 15.0), 3));

        assertEquals(1, cart.size());
        assertEquals(4, cart.get(0).getQuantity());
        assertEquals(4, cart.get(0).getMaxStock());
        assertEquals(15.0, cart.get(0).getPrice());
        assertEquals(60.0, cart.get(0).getSubtotal());
    }

    @Test
    void rejectsInvalidInputsAndOutOfStockBooks() {
        assertThrows(IllegalArgumentException.class, () -> cartService.addToCart(null, book(1L, 2, 5.0), 1));
        assertThrows(IllegalArgumentException.class, () -> cartService.addToCart(new ArrayList<>(), null, 1));
        assertThrows(IllegalArgumentException.class, () -> cartService.addToCart(new ArrayList<>(), book(1L, 2, 5.0), 0));
        assertThrows(IllegalStateException.class, () -> cartService.addToCart(new ArrayList<>(), book(1L, 0, 5.0), 1));
    }

    @Test
    void updatesRemovesAndClearsCartItems() {
        List<CartItem> cart = new ArrayList<>(List.of(
                new CartItem(1L, "One", "Author", null, 10.0, 2, 5),
                new CartItem(2L, "Two", "Author", null, 20.0, 1, 5)));

        assertTrue(cartService.updateQuantity(cart, 1L, 8, 3));
        assertEquals(3, cart.get(0).getQuantity());
        assertEquals(3, cart.get(0).getMaxStock());
        assertFalse(cartService.updateQuantity(cart, 1L, 0, 3));
        assertEquals(1, cart.size());
        cartService.removeItem(cart, 2L);
        assertEquals(0, cartService.calculateTotalCount(cart));

        cart.add(new CartItem(3L, "Three", "Author", null, 4.0, 2, 4));
        cartService.clearCart(cart);
        assertTrue(cart.isEmpty());
        assertEquals(0.0, cartService.calculateTotal(null));
        assertFalse(cartService.updateQuantity(null, 3L, 1, 4));
    }

    private Book book(Long id, int quantity, double price) {
        Book book = new Book("Test Book", "Test Author", null, price, null, quantity, null);
        book.setId(id);
        return book;
    }
}

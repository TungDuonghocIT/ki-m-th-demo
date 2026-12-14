package com.bookshop.service;

import com.bookshop.dto.CartItem;
import com.bookshop.entity.Book;
import com.bookshop.entity.Order;
import com.bookshop.entity.OrderStatus;
import com.bookshop.entity.User;
import com.bookshop.repository.BookRepository;
import com.bookshop.repository.OrderRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OrderServiceTest {

    @Mock
    private OrderRepository orderRepository;
    @Mock
    private BookRepository bookRepository;
    @InjectMocks
    private OrderService orderService;

    @Test
    void createsOrderAndDeductsStockUsingCurrentBookPrice() {
        User user = user(11L, "USER");
        Book book = book(4L, 10, 15.0);
        when(bookRepository.findById(4L)).thenReturn(Optional.of(book));
        when(orderRepository.save(any(Order.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Order order = orderService.createOrder(user,
                List.of(new CartItem(4L, "Stale title", "Author", null, 1.0, 2, 10)),
                "  Reader  ", " 0123456789 ", " Hanoi ");

        assertEquals(OrderStatus.PENDING, order.getStatus());
        assertEquals("Reader", order.getFullname());
        assertEquals("0123456789", order.getPhone());
        assertEquals("Hanoi", order.getAddress());
        assertEquals(30.0, order.getTotalAmount());
        assertEquals(8, book.getQuantity());
        assertEquals(1, order.getItems().size());
        assertEquals(15.0, order.getItems().get(0).getPrice());
        verify(bookRepository).save(book);
    }

    @Test
    void rejectsMissingUserCartShippingDataAndInvalidPhone() {
        User user = user(11L, "USER");
        assertThrows(IllegalStateException.class,
                () -> orderService.createOrder(user(null, "USER"), List.of(), "Name", "0123456789", "Address"));
        assertThrows(IllegalArgumentException.class,
                () -> orderService.createOrder(user, List.of(), "Name", "0123456789", "Address"));
        assertThrows(IllegalArgumentException.class,
                () -> orderService.createOrder(user, List.of(new CartItem(4L, "Book", "Author", null, 10.0, 1, 2)),
                        " ", "0123456789", "Address"));
        assertThrows(IllegalArgumentException.class,
                () -> orderService.createOrder(user, List.of(new CartItem(4L, "Book", "Author", null, 10.0, 1, 2)),
                        "Name", "bad-phone", "Address"));
        verifyNoInteractions(bookRepository, orderRepository);
    }

    @Test
    void rejectsUnavailableBooksAndInvalidQuantitiesWithoutSavingOrder() {
        User user = user(11L, "USER");
        when(bookRepository.findById(4L)).thenReturn(Optional.empty());
        assertThrows(IllegalArgumentException.class,
                () -> orderService.createOrder(user, List.of(new CartItem(4L, "Book", "Author", null, 10.0, 1, 2)),
                        "Name", "0123456789", "Address"));

        Book outOfStock = book(4L, 0, 10.0);
        when(bookRepository.findById(4L)).thenReturn(Optional.of(outOfStock));
        assertThrows(IllegalStateException.class,
                () -> orderService.createOrder(user, List.of(new CartItem(4L, "Book", "Author", null, 10.0, 1, 2)),
                        "Name", "0123456789", "Address"));
        verify(orderRepository, never()).save(any(Order.class));
    }

    @Test
    void enforcesOrderOwnershipAndAllowsOwnerOrAdmin() {
        User owner = user(11L, "USER");
        User otherUser = user(22L, "USER");
        User admin = user(33L, "ADMIN");
        Order order = new Order();
        order.setId(5L);
        order.setUser(owner);
        when(orderRepository.findById(5L)).thenReturn(Optional.of(order));

        assertSame(order, orderService.getOrderForUser(5L, owner));
        assertSame(order, orderService.getOrderForUser(5L, admin));
        assertThrows(SecurityException.class, () -> orderService.getOrderForUser(5L, otherUser));
        assertThrows(SecurityException.class, () -> orderService.getOrderForUser(5L, null));
    }

    @Test
    void updatesStatusAndCalculatesRevenueExcludingCancelledOrders() {
        Order order = new Order();
        order.setId(5L);
        when(orderRepository.findById(5L)).thenReturn(Optional.of(order));
        when(orderRepository.save(any(Order.class))).thenAnswer(invocation -> invocation.getArgument(0));

        assertEquals(OrderStatus.SHIPPING, orderService.updateOrderStatus(5L, " shipping ").getStatus());
        assertThrows(IllegalArgumentException.class, () -> orderService.updateOrderStatus(5L, "unknown"));

        Order paid = new Order();
        paid.setTotalAmount(120.0);
        Order cancelled = new Order();
        cancelled.setTotalAmount(80.0);
        cancelled.setStatus(OrderStatus.CANCELLED);
        Order noTotal = new Order();
        noTotal.setStatus(OrderStatus.PENDING);
        assertEquals(120.0, orderService.calculateActualRevenueFromList(List.of(paid, cancelled, noTotal)));
        assertEquals(0.0, orderService.calculateActualRevenueFromList(null));
        when(orderRepository.calculateActualRevenue()).thenReturn(null);
        assertEquals(0.0, orderService.getActualRevenue());
    }

    private User user(Long id, String role) {
        User user = new User("reader" + id, "encoded", "Reader", null, null, null, role);
        user.setId(id);
        return user;
    }

    private Book book(Long id, int quantity, double price) {
        Book book = new Book("Book", "Author", null, price, null, quantity, null);
        book.setId(id);
        return book;
    }
}

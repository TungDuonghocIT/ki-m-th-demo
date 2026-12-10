package com.bookshop.service;

import com.bookshop.dto.CartItem;
import com.bookshop.entity.*;
import com.bookshop.repository.BookRepository;
import com.bookshop.repository.OrderRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Transactional service for order creation, ownership checks, status updates, and revenue calculation.
 */
@Service
public class OrderService {

    private static final Pattern PHONE_PATTERN = Pattern.compile("^[0-9+\\-\\s]{8,15}$");

    private final OrderRepository orderRepository;
    private final BookRepository bookRepository;

    public OrderService(OrderRepository orderRepository, BookRepository bookRepository) {
        this.orderRepository = orderRepository;
        this.bookRepository = bookRepository;
    }

    /**
     * Validates shipping details and stock, creates an order in PENDING state, and deducts inventory.
     */
    @Transactional
    public Order createOrder(User user,
                             List<CartItem> cart,
                             String fullname,
                             String phone,
                             String address) {
        if (user == null || user.getId() == null) {
            throw new IllegalStateException("Vui lòng đăng nhập để đặt hàng!");
        }
        if (cart == null || cart.isEmpty()) {
            throw new IllegalArgumentException("Giỏ hàng của bạn đang trống!");
        }
        if (isBlank(fullname) || isBlank(phone) || isBlank(address)) {
            throw new IllegalArgumentException("Vui lòng nhập đầy đủ họ tên, số điện thoại và địa chỉ giao hàng!");
        }
        String trimmedPhone = phone.trim();
        if (!PHONE_PATTERN.matcher(trimmedPhone).matches()) {
            throw new IllegalArgumentException("Số điện thoại không hợp lệ!");
        }

        Order order = new Order();
        order.setUser(user);
        order.setOrderDate(LocalDateTime.now());
        order.setStatus(OrderStatus.PENDING);
        order.setFullname(fullname.trim());
        order.setPhone(trimmedPhone);
        order.setAddress(address.trim());

        double totalAmount = 0.0;
        for (CartItem cartItem : cart) {
            Book book = bookRepository.findById(cartItem.getBookId())
                    .orElseThrow(() -> new IllegalArgumentException("Sách không tồn tại: " + cartItem.getBookId()));

            int qty = cartItem.getQuantity() != null ? cartItem.getQuantity() : 0;
            if (qty <= 0) {
                throw new IllegalArgumentException("Số lượng sách đặt mua không hợp lệ!");
            }
            if (book.getQuantity() == null || book.getQuantity() < qty) {
                throw new IllegalStateException("Sách '" + book.getTitle() + "' chỉ còn "
                        + (book.getQuantity() != null ? book.getQuantity() : 0) + " cuốn!");
            }

            book.setQuantity(book.getQuantity() - qty);
            bookRepository.save(book);

            double unitPrice = book.getPrice();
            order.addItem(new OrderItem(order, book, qty, unitPrice));
            totalAmount += unitPrice * qty;
        }

        order.setTotalAmount(totalAmount);
        return orderRepository.save(order);
    }

    public List<Order> findByUserId(Long userId) {
        return orderRepository.findByUserIdOrderByOrderDateDesc(userId);
    }

    public List<Order> findAllOrders() {
        return orderRepository.findAllByOrderByOrderDateDesc();
    }

    public Order findById(Long id) {
        if (id == null) {
            throw new IllegalArgumentException("Đơn hàng không tồn tại: null");
        }
        return orderRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Đơn hàng không tồn tại: " + id));
    }

    /**
     * Enforces data isolation: only the order owner or an ADMIN can view order details.
     */
    public Order getOrderForUser(Long orderId, User currentUser) {
        if (currentUser == null) {
            throw new SecurityException("Chưa đăng nhập!");
        }
        Order order = findById(orderId);
        boolean isOwner = order.getUser() != null && order.getUser().getId().equals(currentUser.getId());
        boolean isAdmin = "ADMIN".equals(currentUser.getRole());
        if (!isOwner && !isAdmin) {
            throw new SecurityException("Bạn không có quyền xem đơn hàng này!");
        }
        return order;
    }

    /**
     * Updates order status using one of the 4 allowed OrderStatus enum values.
     */
    @Transactional
    public Order updateOrderStatus(Long orderId, String statusValue) {
        if (isBlank(statusValue)) {
            throw new IllegalArgumentException("Trạng thái đơn hàng không hợp lệ!");
        }
        OrderStatus newStatus;
        try {
            newStatus = OrderStatus.valueOf(statusValue.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("Trạng thái đơn hàng không hợp lệ: " + statusValue);
        }

        Order order = findById(orderId);
        order.setStatus(newStatus);
        return orderRepository.save(order);
    }

    @Transactional
    public void deleteOrder(Long orderId) {
        Order order = findById(orderId);
        orderRepository.delete(order);
    }

    public long countAll() {
        return orderRepository.count();
    }

    /**
     * Calculates actual revenue by excluding CANCELLED orders.
     */
    public double getActualRevenue() {
        Double revenue = orderRepository.calculateActualRevenue();
        return revenue != null ? revenue : 0.0;
    }

    public double calculateActualRevenueFromList(List<Order> orders) {
        if (orders == null || orders.isEmpty()) {
            return 0.0;
        }
        double sum = 0.0;
        for (Order order : orders) {
            if (order.getStatus() != OrderStatus.CANCELLED && order.getTotalAmount() != null) {
                sum += order.getTotalAmount();
            }
        }
        return sum;
    }

    private boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }
}

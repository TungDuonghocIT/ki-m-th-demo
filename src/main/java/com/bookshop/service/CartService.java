package com.bookshop.service;

import com.bookshop.dto.CartItem;
import com.bookshop.entity.Book;
import org.springframework.stereotype.Service;

import java.util.Iterator;
import java.util.List;

/**
 * Pure session-cart management service handling stock caps, item merging, and totals.
 */
@Service
public class CartService {

    /**
     * Adds a book to the cart or increments quantity, enforcing available stock.
     *
     * @return true if requested quantity exceeded stock and was capped
     */
    public boolean addToCart(List<CartItem> cart, Book book, int quantity) {
        if (cart == null) {
            throw new IllegalArgumentException("Giỏ hàng không hợp lệ!");
        }
        if (book == null) {
            throw new IllegalArgumentException("Sách không tồn tại!");
        }
        if (quantity <= 0) {
            throw new IllegalArgumentException("Số lượng mua phải lớn hơn 0!");
        }
        int stock = book.getQuantity() != null ? book.getQuantity() : 0;
        if (stock <= 0) {
            throw new IllegalStateException("Sách '" + book.getTitle() + "' hiện đã hết hàng!");
        }

        boolean capped = false;
        for (CartItem item : cart) {
            if (item.getBookId().equals(book.getId())) {
                int newQty = item.getQuantity() + quantity;
                if (newQty > stock) {
                    newQty = stock;
                    capped = true;
                }
                item.setQuantity(newQty);
                item.setMaxStock(stock);
                item.setPrice(book.getPrice());
                return capped;
            }
        }

        int finalQty = quantity;
        if (finalQty > stock) {
            finalQty = stock;
            capped = true;
        }

        cart.add(new CartItem(
                book.getId(),
                book.getTitle(),
                book.getAuthor(),
                book.getImageUrl(),
                book.getPrice(),
                finalQty,
                stock
        ));
        return capped;
    }

    /**
     * Updates the quantity of an existing cart item; removes it if quantity <= 0.
     *
     * @return true if requested quantity exceeded stock and was capped
     */
    public boolean updateQuantity(List<CartItem> cart, Long bookId, int quantity, int maxStock) {
        if (cart == null || bookId == null) {
            return false;
        }
        Iterator<CartItem> iterator = cart.iterator();
        while (iterator.hasNext()) {
            CartItem item = iterator.next();
            if (item.getBookId().equals(bookId)) {
                if (quantity <= 0) {
                    iterator.remove();
                    return false;
                }
                item.setMaxStock(maxStock);
                if (quantity > maxStock) {
                    item.setQuantity(Math.max(1, maxStock));
                    return true;
                }
                item.setQuantity(quantity);
                return false;
            }
        }
        return false;
    }

    public void removeItem(List<CartItem> cart, Long bookId) {
        if (cart == null || bookId == null) {
            return;
        }
        cart.removeIf(item -> item.getBookId().equals(bookId));
    }

    public void clearCart(List<CartItem> cart) {
        if (cart != null) {
            cart.clear();
        }
    }

    public double calculateTotal(List<CartItem> cart) {
        if (cart == null || cart.isEmpty()) {
            return 0.0;
        }
        double sum = 0.0;
        for (CartItem item : cart) {
            sum += item.getSubtotal();
        }
        return sum;
    }

    public int calculateTotalCount(List<CartItem> cart) {
        if (cart == null || cart.isEmpty()) {
            return 0;
        }
        int total = 0;
        for (CartItem item : cart) {
            total += item.getQuantity() != null ? item.getQuantity() : 0;
        }
        return total;
    }
}

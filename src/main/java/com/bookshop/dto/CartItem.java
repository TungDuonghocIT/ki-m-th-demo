package com.bookshop.dto;

import java.io.Serializable;

public class CartItem implements Serializable {

    private Long bookId;
    private String title;
    private String author;
    private String imageUrl;
    private Double price;
    private Integer quantity;
    private Integer maxStock;

    public CartItem() {
    }

    public CartItem(Long bookId, String title, String author, String imageUrl, Double price, Integer quantity, Integer maxStock) {
        this.bookId = bookId;
        this.title = title;
        this.author = author;
        this.imageUrl = imageUrl;
        this.price = price;
        this.quantity = quantity;
        this.maxStock = maxStock;
    }

    public Long getBookId() {
        return bookId;
    }

    public void setBookId(Long bookId) {
        this.bookId = bookId;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getAuthor() {
        return author;
    }

    public void setAuthor(String author) {
        this.author = author;
    }

    public String getImageUrl() {
        return imageUrl;
    }

    public void setImageUrl(String imageUrl) {
        this.imageUrl = imageUrl;
    }

    public Double getPrice() {
        return price;
    }

    public void setPrice(Double price) {
        this.price = price;
    }

    public Integer getQuantity() {
        return quantity;
    }

    public void setQuantity(Integer quantity) {
        this.quantity = quantity;
    }

    public Integer getMaxStock() {
        return maxStock;
    }

    public void setMaxStock(Integer maxStock) {
        this.maxStock = maxStock;
    }

    public Double getSubtotal() {
        return (price != null ? price : 0.0) * (quantity != null ? quantity : 0);
    }
}

package com.bookshop.entity;

public enum OrderStatus {
    PENDING("Chờ xử lý"),
    SHIPPING("Đang giao"),
    COMPLETED("Đã giao"),
    CANCELLED("Đã hủy");

    private final String displayName;

    OrderStatus(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}

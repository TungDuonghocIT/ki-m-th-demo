package com.bookshop.service;

import com.bookshop.entity.User;
import com.bookshop.repository.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

/**
 * Service for searching and paginating customer (role = USER) accounts.
 */
@Service
public class CustomerService {

    private final UserRepository userRepository;

    public CustomerService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public Page<User> searchCustomers(String keyword, int page, int size) {
        int safePage = Math.max(0, page);
        int safeSize = size <= 0 ? 10 : size;
        PageRequest pageable = PageRequest.of(safePage, safeSize, Sort.by(Sort.Direction.ASC, "id"));

        if (keyword == null || keyword.trim().isEmpty()) {
            return userRepository.findByRole("USER", pageable);
        }
        return userRepository.searchCustomers(keyword.trim(), pageable);
    }
}

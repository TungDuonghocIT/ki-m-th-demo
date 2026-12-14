package com.bookshop.service;

import com.bookshop.entity.User;
import com.bookshop.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CustomerServiceTest {

    @Mock
    private UserRepository userRepository;
    @InjectMocks
    private CustomerService customerService;

    @Test
    void searchesByRoleOrKeywordWithSafePagination() {
        Page<User> customers = new PageImpl<>(List.of(new User()));
        PageRequest safePage = PageRequest.of(0, 10, Sort.by(Sort.Direction.ASC, "id"));
        when(userRepository.findByRole("USER", safePage)).thenReturn(customers);
        when(userRepository.searchCustomers("reader", safePage)).thenReturn(customers);

        assertSame(customers, customerService.searchCustomers(" ", -1, 0));
        assertSame(customers, customerService.searchCustomers(" reader ", -1, 0));
    }
}

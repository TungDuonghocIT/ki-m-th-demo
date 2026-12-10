package com.bookshop.service;

import com.bookshop.entity.User;
import com.bookshop.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private AuthService authService;

    @Test
    void registerTrimsProfileDataHashesPasswordAndAssignsUserRole() {
        when(userRepository.existsByUsername("reader")).thenReturn(false);
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));

        User user = authService.register(" reader ", "secret123", "secret123", " Reader One ",
                " reader@example.com ", " 0123456789 ", " Hanoi ");

        assertEquals("reader", user.getUsername());
        assertEquals("Reader One", user.getFullname());
        assertEquals("reader@example.com", user.getEmail());
        assertEquals("0123456789", user.getPhone());
        assertEquals("Hanoi", user.getAddress());
        assertEquals("USER", user.getRole());
        assertTrue(new BCryptPasswordEncoder().matches("secret123", user.getPassword()));
        verify(userRepository).save(user);
    }

    @Test
    void registerRejectsMissingRequiredFieldsBeforeRepositoryAccess() {
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> authService.register(" ", "secret123", "secret123", "Reader", null, null, null));

        assertEquals("Vui lòng nhập đầy đủ thông tin bắt buộc!", error.getMessage());
        verifyNoInteractions(userRepository);
    }

    @Test
    void registerRejectsMismatchedPasswordsBeforeRepositoryAccess() {
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> authService.register("reader", "secret123", "different", "Reader", null, null, null));

        assertEquals("Mật khẩu xác nhận không trùng khớp!", error.getMessage());
        verifyNoInteractions(userRepository);
    }

    @Test
    void registerRejectsDuplicateUsernameWithoutSaving() {
        when(userRepository.existsByUsername("reader")).thenReturn(true);

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> authService.register(" reader ", "secret123", "secret123", "Reader", null, null, null));

        assertEquals("Tên đăng nhập đã tồn tại!", error.getMessage());
        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void authenticateReturnsUserWhenPasswordMatches() {
        User user = new User("reader", new BCryptPasswordEncoder().encode("secret123"),
                "Reader", null, null, null, "USER");
        when(userRepository.findByUsername("reader")).thenReturn(Optional.of(user));

        assertSame(user, authService.authenticate(" reader ", "secret123"));
    }

    @Test
    void authenticateRejectsBlankCredentials() {
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> authService.authenticate("reader", " "));

        assertEquals("Tên đăng nhập hoặc mật khẩu không đúng!", error.getMessage());
        verifyNoInteractions(userRepository);
    }

    @Test
    void authenticateRejectsUnknownUsernameAndWrongPassword() {
        when(userRepository.findByUsername("missing")).thenReturn(Optional.empty());
        IllegalArgumentException unknownUser = assertThrows(IllegalArgumentException.class,
                () -> authService.authenticate("missing", "secret123"));

        User user = new User("reader", new BCryptPasswordEncoder().encode("secret123"),
                "Reader", null, null, null, "USER");
        when(userRepository.findByUsername("reader")).thenReturn(Optional.of(user));
        IllegalArgumentException wrongPassword = assertThrows(IllegalArgumentException.class,
                () -> authService.authenticate("reader", "wrong"));

        assertEquals("Tên đăng nhập hoặc mật khẩu không đúng!", unknownUser.getMessage());
        assertEquals("Tên đăng nhập hoặc mật khẩu không đúng!", wrongPassword.getMessage());
    }
}
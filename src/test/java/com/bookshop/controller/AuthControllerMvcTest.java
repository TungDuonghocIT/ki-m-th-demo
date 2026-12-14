package com.bookshop.controller;

import com.bookshop.entity.User;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import com.bookshop.repository.UserRepository;

import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class AuthControllerMvcTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Test
    void loginPageRendersAfterSuccessfulRegistrationRedirect() throws Exception {
        mockMvc.perform(get("/auth/login").param("success", "true"))
                .andExpect(status().isOk())
                .andExpect(view().name("auth/login"))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Đăng nhập")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Đăng ký thành công! Hãy đăng nhập.")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("name=\"username\"")));
    }

    @Test
    void loginPageDoesNotShowSuccessMessageWithoutSuccessFlag() throws Exception {
        mockMvc.perform(get("/auth/login").param("success", "false"))
                .andExpect(status().isOk())
                .andExpect(view().name("auth/login"))
                .andExpect(model().attributeDoesNotExist("successMessage"));
    }

    @Test
    void registerPageRendersForm() throws Exception {
        mockMvc.perform(get("/auth/register"))
                .andExpect(status().isOk())
                .andExpect(view().name("auth/register"))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("name=\"confirmPassword\"")));
    }

    @Test
    void successfulRegistrationRedirectsToLoginWithSuccessMessage() throws Exception {
        String username = uniqueUsername();

        mockMvc.perform(post("/auth/register")
                        .param("username", username)
                        .param("password", "secret123")
                        .param("confirmPassword", "secret123")
                        .param("fullname", "Reader One"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/auth/login?success=true"));

        mockMvc.perform(get("/auth/login").param("success", "true"))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Đăng ký thành công! Hãy đăng nhập.")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("name=\"username\"")));
    }

    @Test
    void invalidRegistrationRendersFormWithError() throws Exception {
        String username = uniqueUsername();

        mockMvc.perform(post("/auth/register")
                        .param("username", username)
                        .param("password", "secret123")
                        .param("confirmPassword", "wrong")
                        .param("fullname", "Reader One"))
                .andExpect(status().isOk())
                .andExpect(view().name("auth/register"))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Mật khẩu xác nhận không trùng khớp!")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("value=\"" + username + "\"")));
    }

    @Test
    void registrationRejectsMissingRequiredFields() throws Exception {
        mockMvc.perform(post("/auth/register")
                        .param("username", " ")
                        .param("password", "secret123")
                        .param("confirmPassword", "secret123")
                        .param("fullname", "Reader One"))
                .andExpect(status().isOk())
                .andExpect(view().name("auth/register"))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Vui lòng nhập đầy đủ thông tin bắt buộc!")));
    }

    @Test
    void registrationRejectsAnExistingUsername() throws Exception {
        String username = uniqueUsername();
        userRepository.saveAndFlush(new User(username, "encoded", "Existing Reader",
                null, null, null, "USER"));

        mockMvc.perform(post("/auth/register")
                        .param("username", username)
                        .param("password", "secret123")
                        .param("confirmPassword", "secret123")
                        .param("fullname", "New Reader"))
                .andExpect(status().isOk())
                .andExpect(view().name("auth/register"))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Tên đăng nhập đã tồn tại!")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("value=\"" + username + "\"")));
    }

    @Test
    void invalidLoginRendersLoginFormWithError() throws Exception {
        String username = uniqueUsername();

        mockMvc.perform(post("/auth/login")
                        .param("username", username)
                        .param("password", "wrong"))
                .andExpect(status().isOk())
                .andExpect(view().name("auth/login"))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Tên đăng nhập hoặc mật khẩu không đúng!")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("value=\"" + username + "\"")));
    }

    @Test
    void customerAndAdminLoginRedirectToDifferentDestinations() throws Exception {
        String customerUsername = uniqueUsername();
        String adminUsername = uniqueUsername();
        BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
        userRepository.saveAndFlush(new User(customerUsername, encoder.encode("secret123"),
                "Reader", null, null, null, "USER"));
        userRepository.saveAndFlush(new User(adminUsername, encoder.encode("secret123"),
                "Admin", null, null, null, "ADMIN"));

        mockMvc.perform(post("/auth/login").param("username", customerUsername).param("password", "secret123"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/"))
                .andExpect(request().sessionAttribute("username", customerUsername))
                .andExpect(request().sessionAttribute("userRole", "USER"));

        mockMvc.perform(post("/auth/login").param("username", adminUsername).param("password", "secret123"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/dashboard"))
                .andExpect(request().sessionAttribute("username", adminUsername))
                .andExpect(request().sessionAttribute("userRole", "ADMIN"));
    }

    @Test
    void logoutInvalidatesExistingSessionAndRedirectsHome() throws Exception {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute("username", uniqueUsername());

        mockMvc.perform(get("/auth/logout").session(session))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/"));

        org.junit.jupiter.api.Assertions.assertTrue(session.isInvalid());
    }

    @Test
    void logoutWithoutSessionStillRedirectsHome() throws Exception {
        mockMvc.perform(get("/auth/logout"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/"));
    }

    private String uniqueUsername() {
        return "test-" + UUID.randomUUID();
    }
}
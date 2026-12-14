package com.bookshop.controller;

import com.bookshop.entity.Book;
import com.bookshop.entity.Category;
import com.bookshop.entity.Order;
import com.bookshop.entity.OrderStatus;
import com.bookshop.entity.User;
import com.bookshop.service.BookService;
import com.bookshop.service.CategoryService;
import com.bookshop.service.CustomerService;
import com.bookshop.service.ExcelExportService;
import com.bookshop.service.OrderService;
import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.ui.ExtendedModelMap;
import org.springframework.web.servlet.mvc.support.RedirectAttributesModelMap;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class AdminControllerTest {

    private final BookService bookService = mock(BookService.class);
    private final CategoryService categoryService = mock(CategoryService.class);
    private final CustomerService customerService = mock(CustomerService.class);
    private final OrderService orderService = mock(OrderService.class);
    private final ExcelExportService excelExportService = mock(ExcelExportService.class);
    private final AdminController controller = new AdminController(bookService, categoryService,
            customerService, orderService, excelExportService);

    @Test
    void dashboardRequiresAdminAndDisplaysCountsForAdministrators() {
        assertEquals("redirect:/auth/login", controller.dashboard(new MockHttpSession(), new ExtendedModelMap()));

        when(bookService.countAll()).thenReturn(12L);
        when(orderService.countAll()).thenReturn(7L);
        when(orderService.getActualRevenue()).thenReturn(1250.0);
        ExtendedModelMap model = new ExtendedModelMap();

        assertEquals("admin/dashboard", controller.dashboard(adminSession(), model));
        assertEquals(12L, model.get("totalBooks"));
        assertEquals(7L, model.get("totalOrders"));
        assertEquals(1250.0, model.get("totalRevenue"));
    }

    @Test
    void categoryCreationHandlesSuccessAndValidationFailure() {
        RedirectAttributesModelMap flash = new RedirectAttributesModelMap();
        when(categoryService.saveCategory(any(Category.class))).thenAnswer(invocation -> invocation.getArgument(0));

        assertEquals("redirect:/admin/categories",
                controller.createCategory(" Fiction ", " Novels ", adminSession(), flash, new ExtendedModelMap()));
        assertEquals("Thêm danh mục mới thành công!", flash.getFlashAttributes().get("success"));

        when(categoryService.saveCategory(any(Category.class)))
                .thenThrow(new IllegalArgumentException("Tên danh mục không được để trống!"));
        ExtendedModelMap model = new ExtendedModelMap();
        assertEquals("admin/category-form",
                controller.createCategory(" ", null, adminSession(), flash, model));
        assertEquals("Tên danh mục không được để trống!", model.get("error"));
    }

    @Test
    void bookJsonApiRejectsNonAdminsAndCreatesValidatedBooks() {
        Map<String, Object> payload = Map.of(
                "title", "Test Book",
                "author", "Test Author",
                "categoryId", 7,
                "price", 12.5,
                "quantity", 4);

        assertEquals(HttpStatus.UNAUTHORIZED,
                controller.createBookApi(payload, new MockHttpSession()).getStatusCode());

        Category category = new Category("Fiction", null);
        Book saved = new Book("Test Book", "Test Author", null, 12.5, null, 4, category);
        saved.setId(21L);
        when(bookService.saveBook(isNull(), eq("Test Book"), eq("Test Author"), eq(7L),
                eq(12.5), eq(4), isNull(), isNull(), isNull())).thenReturn(saved);

        var response = controller.createBookApi(payload, adminSession());
        assertEquals(HttpStatus.CREATED, response.getStatusCode());
        assertTrue((Boolean) response.getBody().get("success"));
        assertEquals("Test Book", ((Map<?, ?>) response.getBody().get("data")).get("title"));

        Map<String, Object> invalidPayload = Map.of("title", "Test Book", "price", "not-a-number");
        assertEquals(HttpStatus.BAD_REQUEST,
                controller.createBookApi(invalidPayload, adminSession()).getStatusCode());
    }

    @Test
    void customerListingReturnsJsonDtoForTheRequestedPage() {
        User customer = new User("reader", "encoded", "Reader", "reader@example.com",
                "0123456789", "Hanoi", "USER");
        customer.setId(5L);
        Page<User> customers = new PageImpl<>(List.of(customer));
        when(customerService.searchCustomers(" reader ", 1, 10)).thenReturn(customers);
        HttpServletRequest request = new MockHttpServletRequest();

        Object result = controller.listCustomers(" reader ", 1, 10, "json",
                adminSession(), request, new ExtendedModelMap());

        assertInstanceOf(org.springframework.http.ResponseEntity.class, result);
        Map<?, ?> body = (Map<?, ?>) ((org.springframework.http.ResponseEntity<?>) result).getBody();
        assertEquals(1L, body.get("totalElements"));
        Map<?, ?> firstCustomer = (Map<?, ?>) ((List<?>) body.get("customers")).get(0);
        assertEquals("reader", firstCustomer.get("username"));
        assertEquals("USER", firstCustomer.get("role"));
    }

    @Test
    void statusUpdateReturnsJsonSuccessOrValidationError() {
        Order order = new Order();
        order.setId(15L);
        order.setStatus(OrderStatus.COMPLETED);
        when(orderService.updateOrderStatus(15L, "COMPLETED")).thenReturn(order);
        HttpServletRequest request = new MockHttpServletRequest();

        var success = (org.springframework.http.ResponseEntity<?>) controller.updateOrderStatus(
                15L, "COMPLETED", "json", adminSession(), request, new RedirectAttributesModelMap());
        assertEquals(HttpStatus.OK, success.getStatusCode());
        assertTrue((Boolean) ((Map<?, ?>) success.getBody()).get("success"));

        when(orderService.updateOrderStatus(15L, "INVALID"))
                .thenThrow(new IllegalArgumentException("Trạng thái đơn hàng không hợp lệ"));
        var failure = (org.springframework.http.ResponseEntity<?>) controller.updateOrderStatus(
                15L, "INVALID", "json", adminSession(), request, new RedirectAttributesModelMap());
        assertEquals(HttpStatus.BAD_REQUEST, failure.getStatusCode());
    }

    @Test
    void exportJsonReturnsRevenueSummaryWithoutGeneratingWorkbook() {
        when(orderService.findAllOrders()).thenReturn(List.of());
        when(orderService.getActualRevenue()).thenReturn(987.6);
        HttpServletRequest request = new MockHttpServletRequest();

        var result = (org.springframework.http.ResponseEntity<?>) controller.exportExcel(
                "json", adminSession(), request);
        Map<?, ?> body = (Map<?, ?>) result.getBody();

        assertEquals(HttpStatus.OK, result.getStatusCode());
        assertEquals(988L, body.get("totalRevenue"));
        assertTrue((Boolean) body.get("excludedCancelledOrders"));
        verifyNoInteractions(excelExportService);
    }

    private MockHttpSession adminSession() {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute("loggedUser", new User());
        session.setAttribute("userRole", "ADMIN");
        return session;
    }
}

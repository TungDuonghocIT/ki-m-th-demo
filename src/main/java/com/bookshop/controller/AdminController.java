package com.bookshop.controller;

import com.bookshop.config.AuthInterceptor;
import com.bookshop.entity.*;
import com.bookshop.service.*;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.*;

/**
 * Controller for all Admin management features (UC-10, UC-11, UC-12, UC-13, UC-14).
 */
@Controller
@RequestMapping("/admin")
public class AdminController {

    private final BookService bookService;
    private final CategoryService categoryService;
    private final CustomerService customerService;
    private final OrderService orderService;
    private final ExcelExportService excelExportService;

    public AdminController(BookService bookService,
                           CategoryService categoryService,
                           CustomerService customerService,
                           OrderService orderService,
                           ExcelExportService excelExportService) {
        this.bookService = bookService;
        this.categoryService = categoryService;
        this.customerService = customerService;
        this.orderService = orderService;
        this.excelExportService = excelExportService;
    }

    private boolean checkAdmin(HttpSession session) {
        return AuthInterceptor.isAdmin(session);
    }

    private boolean wantsJson(HttpServletRequest request, String format) {
        if ("json".equalsIgnoreCase(format)) {
            return true;
        }
        String accept = request.getHeader(HttpHeaders.ACCEPT);
        return accept != null && accept.contains(MediaType.APPLICATION_JSON_VALUE)
                && !accept.contains(MediaType.TEXT_HTML_VALUE);
    }

    // ==================== UC-14: Dashboard & Excel Export ====================

    @GetMapping({"", "/", "/dashboard"})
    public String dashboard(HttpSession session, Model model) {
        if (!checkAdmin(session)) {
            return "redirect:/auth/login";
        }
        model.addAttribute("activeTab", "dashboard");
        model.addAttribute("totalBooks", bookService.countAll());
        model.addAttribute("totalOrders", orderService.countAll());
        model.addAttribute("totalRevenue", orderService.getActualRevenue());
        return "admin/dashboard";
    }

    @GetMapping("/export-excel")
    public Object exportExcel(@RequestParam(required = false) String format,
                              HttpSession session,
                              HttpServletRequest request) {
        if (!checkAdmin(session)) {
            return "redirect:/auth/login";
        }

        List<Order> orders = orderService.findAllOrders();
        double actualRevenue = orderService.getActualRevenue();

        if (wantsJson(request, format)) {
            Map<String, Object> body = new LinkedHashMap<>();
            body.put("status", "SUCCESS");
            body.put("fileName", "Bao_cao_doanh_thu_BOOKSHOP.xlsx");
            body.put("totalRevenue", Math.round(actualRevenue));
            body.put("excludedCancelledOrders", true);
            return ResponseEntity.ok(body);
        }

        byte[] excelBytes = excelExportService.exportRevenueReport(orders, actualRevenue);
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.parseMediaType(
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"));
        headers.set(HttpHeaders.CONTENT_DISPOSITION,
                "attachment; filename=\"Bao_cao_doanh_thu_BOOKSHOP.xlsx\"");
        headers.setContentLength(excelBytes.length);
        return new ResponseEntity<>(excelBytes, headers, HttpStatus.OK);
    }

    // ==================== UC-10: Category Management ====================

    @GetMapping("/categories")
    public String listCategories(HttpSession session, Model model) {
        if (!checkAdmin(session)) {
            return "redirect:/auth/login";
        }
        model.addAttribute("activeTab", "categories");
        model.addAttribute("categories", categoryService.findAll());
        return "admin/categories";
    }

    @GetMapping("/categories/create")
    public String showCreateCategoryForm(HttpSession session, Model model) {
        if (!checkAdmin(session)) {
            return "redirect:/auth/login";
        }
        model.addAttribute("activeTab", "categories");
        model.addAttribute("category", new Category());
        model.addAttribute("isEdit", false);
        return "admin/category-form";
    }

    @PostMapping("/categories/create")
    public String createCategory(@RequestParam String name,
                                 @RequestParam(required = false) String description,
                                 HttpSession session,
                                 RedirectAttributes redirectAttributes,
                                 Model model) {
        if (!checkAdmin(session)) {
            return "redirect:/auth/login";
        }
        try {
            Category category = new Category(name, description);
            categoryService.saveCategory(category);
            redirectAttributes.addFlashAttribute("success", "Thêm danh mục mới thành công!");
            return "redirect:/admin/categories";
        } catch (IllegalArgumentException ex) {
            model.addAttribute("activeTab", "categories");
            model.addAttribute("error", ex.getMessage());
            model.addAttribute("category", new Category(name, description));
            model.addAttribute("isEdit", false);
            return "admin/category-form";
        }
    }

    @GetMapping("/categories/update/{id}")
    public String showUpdateCategoryForm(@PathVariable Long id, HttpSession session, Model model) {
        if (!checkAdmin(session)) {
            return "redirect:/auth/login";
        }
        Category category = categoryService.findById(id);
        model.addAttribute("activeTab", "categories");
        model.addAttribute("category", category);
        model.addAttribute("isEdit", true);
        return "admin/category-form";
    }

    @PostMapping("/categories/update/{id}")
    public String updateCategory(@PathVariable Long id,
                                 @RequestParam String name,
                                 @RequestParam(required = false) String description,
                                 HttpSession session,
                                 RedirectAttributes redirectAttributes,
                                 Model model) {
        if (!checkAdmin(session)) {
            return "redirect:/auth/login";
        }
        Category existing = categoryService.findById(id);
        try {
            existing.setName(name);
            existing.setDescription(description);
            categoryService.saveCategory(existing);
            redirectAttributes.addFlashAttribute("success", "Cập nhật danh mục thành công!");
            return "redirect:/admin/categories";
        } catch (IllegalArgumentException ex) {
            model.addAttribute("activeTab", "categories");
            model.addAttribute("error", ex.getMessage());
            model.addAttribute("category", existing);
            model.addAttribute("isEdit", true);
            return "admin/category-form";
        }
    }

    @GetMapping("/categories/delete/{id}")
    public String deleteCategory(@PathVariable Long id,
                                 HttpSession session,
                                 RedirectAttributes redirectAttributes) {
        if (!checkAdmin(session)) {
            return "redirect:/auth/login";
        }
        try {
            categoryService.deleteCategory(id);
            redirectAttributes.addFlashAttribute("success", "Xóa danh mục thành công!");
        } catch (IllegalStateException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/admin/categories";
    }

    // ==================== UC-11: Book Management ====================

    @GetMapping("/books")
    public String listBooks(@RequestParam(defaultValue = "0") int page,
                            @RequestParam(defaultValue = "5") int size,
                            HttpSession session,
                            Model model) {
        if (!checkAdmin(session)) {
            return "redirect:/auth/login";
        }
        Page<Book> bookPage = bookService.findAllPaginated(page, size);
        model.addAttribute("activeTab", "books");
        model.addAttribute("bookPage", bookPage);
        model.addAttribute("books", bookPage.getContent());
        return "admin/books";
    }

    @GetMapping("/create")
    public String showCreateBookForm(HttpSession session, Model model) {
        if (!checkAdmin(session)) {
            return "redirect:/auth/login";
        }
        model.addAttribute("activeTab", "books");
        model.addAttribute("book", new Book());
        model.addAttribute("allCategories", categoryService.findAll());
        model.addAttribute("isEdit", false);
        return "admin/book-form";
    }

    @PostMapping("/create")
    public String createBookForm(@RequestParam(required = false) String title,
                                 @RequestParam(required = false) String author,
                                 @RequestParam(required = false) Long categoryId,
                                 @RequestParam(required = false) String price,
                                 @RequestParam(required = false) String quantity,
                                 @RequestParam(required = false) String description,
                                 @RequestParam(required = false) String imageUrl,
                                 @RequestParam(required = false) MultipartFile imageFile,
                                 HttpSession session,
                                 RedirectAttributes redirectAttributes,
                                 Model model) {
        if (!checkAdmin(session)) {
            return "redirect:/auth/login";
        }
        try {
            Double parsedPrice = parsePositiveDouble(price);
            Integer parsedQuantity = parseInteger(quantity);
            bookService.saveBook(null, title, author, categoryId, parsedPrice, parsedQuantity, description, imageUrl, imageFile);
            redirectAttributes.addFlashAttribute("success", "Thêm sách mới thành công!");
            return "redirect:/admin/books";
        } catch (IllegalArgumentException | IllegalStateException ex) {
            model.addAttribute("activeTab", "books");
            model.addAttribute("error", ex.getMessage());
            Book draft = new Book();
            draft.setTitle(title);
            draft.setAuthor(author);
            draft.setDescription(description);
            draft.setImageUrl(imageUrl);
            model.addAttribute("book", draft);
            model.addAttribute("rawPrice", price);
            model.addAttribute("rawQuantity", quantity);
            model.addAttribute("selectedCategoryId", categoryId);
            model.addAttribute("allCategories", categoryService.findAll());
            model.addAttribute("isEdit", false);
            return "admin/book-form";
        }
    }

    @PostMapping(value = "/create", consumes = MediaType.APPLICATION_JSON_VALUE)
    @ResponseBody
    public ResponseEntity<Map<String, Object>> createBookApi(@RequestBody Map<String, Object> payload,
                                                             HttpSession session) {
        if (!checkAdmin(session)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("success", false, "message", "Chưa đăng nhập với quyền ADMIN"));
        }
        try {
            String title = payload.get("title") != null ? payload.get("title").toString() : null;
            String author = payload.get("author") != null ? payload.get("author").toString() : null;
            Long categoryId = payload.get("categoryId") != null ? Long.valueOf(payload.get("categoryId").toString()) : null;
            Double price = payload.get("price") != null ? Double.valueOf(payload.get("price").toString()) : null;
            Integer quantity = payload.get("quantity") != null ? Integer.valueOf(payload.get("quantity").toString()) : null;
            String description = payload.get("description") != null ? payload.get("description").toString() : null;
            String imageUrl = payload.get("imageUrl") != null ? payload.get("imageUrl").toString() : null;

            Book saved = bookService.saveBook(null, title, author, categoryId, price, quantity, description, imageUrl, null);

            Map<String, Object> data = new LinkedHashMap<>();
            data.put("id", saved.getId());
            data.put("title", saved.getTitle());
            data.put("category", saved.getCategory() != null ? saved.getCategory().getName() : null);
            data.put("price", saved.getPrice() != null ? Math.round(saved.getPrice()) : 0);
            data.put("quantity", saved.getQuantity());

            Map<String, Object> res = new LinkedHashMap<>();
            res.put("success", true);
            res.put("message", "Thêm sách mới thành công.");
            res.put("data", data);
            return ResponseEntity.status(HttpStatus.CREATED).body(res);
        } catch (IllegalArgumentException | IllegalStateException ex) {
            return ResponseEntity.badRequest().body(Map.of("success", false, "message", ex.getMessage()));
        }
    }

    @GetMapping("/books/edit/{id}")
    public String showEditBookForm(@PathVariable Long id, HttpSession session, Model model) {
        if (!checkAdmin(session)) {
            return "redirect:/auth/login";
        }
        Book book = bookService.findById(id);
        model.addAttribute("activeTab", "books");
        model.addAttribute("book", book);
        model.addAttribute("selectedCategoryId", book.getCategory() != null ? book.getCategory().getId() : null);
        model.addAttribute("rawPrice", book.getPrice() != null ? String.valueOf(Math.round(book.getPrice())) : "");
        model.addAttribute("rawQuantity", book.getQuantity() != null ? String.valueOf(book.getQuantity()) : "");
        model.addAttribute("allCategories", categoryService.findAll());
        model.addAttribute("isEdit", true);
        return "admin/book-form";
    }

    @PostMapping("/books/edit/{id}")
    public String updateBook(@PathVariable Long id,
                             @RequestParam(required = false) String title,
                             @RequestParam(required = false) String author,
                             @RequestParam(required = false) Long categoryId,
                             @RequestParam(required = false) String price,
                             @RequestParam(required = false) String quantity,
                             @RequestParam(required = false) String description,
                             @RequestParam(required = false) String imageUrl,
                             @RequestParam(required = false) MultipartFile imageFile,
                             HttpSession session,
                             RedirectAttributes redirectAttributes,
                             Model model) {
        if (!checkAdmin(session)) {
            return "redirect:/auth/login";
        }
        try {
            Double parsedPrice = parsePositiveDouble(price);
            Integer parsedQuantity = parseInteger(quantity);
            bookService.saveBook(id, title, author, categoryId, parsedPrice, parsedQuantity, description, imageUrl, imageFile);
            redirectAttributes.addFlashAttribute("success", "Cập nhật sách thành công!");
            return "redirect:/admin/books";
        } catch (IllegalArgumentException | IllegalStateException ex) {
            Book existing = bookService.findById(id);
            existing.setTitle(title);
            existing.setAuthor(author);
            existing.setDescription(description);
            model.addAttribute("activeTab", "books");
            model.addAttribute("error", ex.getMessage());
            model.addAttribute("book", existing);
            model.addAttribute("rawPrice", price);
            model.addAttribute("rawQuantity", quantity);
            model.addAttribute("selectedCategoryId", categoryId);
            model.addAttribute("allCategories", categoryService.findAll());
            model.addAttribute("isEdit", true);
            return "admin/book-form";
        }
    }

    @GetMapping("/books/delete/{id}")
    public String deleteBook(@PathVariable Long id,
                             HttpSession session,
                             RedirectAttributes redirectAttributes) {
        if (!checkAdmin(session)) {
            return "redirect:/auth/login";
        }
        try {
            bookService.deleteBook(id);
            redirectAttributes.addFlashAttribute("success", "Xóa sách thành công!");
        } catch (IllegalStateException | IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/admin/books";
    }

    // ==================== UC-12: Customer Management ====================

    @GetMapping("/customers")
    public Object listCustomers(@RequestParam(required = false) String keyword,
                                @RequestParam(defaultValue = "0") int page,
                                @RequestParam(defaultValue = "10") int size,
                                @RequestParam(required = false) String format,
                                HttpSession session,
                                HttpServletRequest request,
                                Model model) {
        if (!checkAdmin(session)) {
            return "redirect:/auth/login";
        }
        Page<User> customerPage = customerService.searchCustomers(keyword, page, size);

        if (wantsJson(request, format)) {
            List<Map<String, Object>> dtoList = new ArrayList<>();
            for (User u : customerPage.getContent()) {
                Map<String, Object> item = new LinkedHashMap<>();
                item.put("id", u.getId());
                item.put("username", u.getUsername());
                item.put("fullname", u.getFullname());
                item.put("email", u.getEmail());
                item.put("phone", u.getPhone());
                item.put("address", u.getAddress());
                item.put("role", u.getRole());
                dtoList.add(item);
            }
            Map<String, Object> body = new LinkedHashMap<>();
            body.put("totalElements", customerPage.getTotalElements());
            body.put("customers", dtoList);
            return ResponseEntity.ok(body);
        }

        model.addAttribute("activeTab", "customers");
        model.addAttribute("customerPage", customerPage);
        model.addAttribute("customers", customerPage.getContent());
        model.addAttribute("keyword", keyword != null ? keyword.trim() : "");
        return "admin/customers";
    }

    // ==================== UC-13: Order Management ====================

    @GetMapping("/orders")
    public String listOrders(HttpSession session, Model model) {
        if (!checkAdmin(session)) {
            return "redirect:/auth/login";
        }
        model.addAttribute("activeTab", "orders");
        model.addAttribute("orders", orderService.findAllOrders());
        model.addAttribute("statuses", OrderStatus.values());
        return "admin/orders";
    }

    @PostMapping("/orders/update-status")
    public Object updateOrderStatus(@RequestParam Long orderId,
                                    @RequestParam String status,
                                    @RequestParam(required = false) String format,
                                    HttpSession session,
                                    HttpServletRequest request,
                                    RedirectAttributes redirectAttributes) {
        if (!checkAdmin(session)) {
            return "redirect:/auth/login";
        }
        try {
            Order updated = orderService.updateOrderStatus(orderId, status);
            String msg = "Cập nhật trạng thái đơn hàng #" + updated.getId() + " thành công!";
            if (wantsJson(request, format)) {
                Map<String, Object> res = new LinkedHashMap<>();
                res.put("success", true);
                res.put("orderId", updated.getId());
                res.put("status", updated.getStatus().name());
                res.put("message", msg);
                return ResponseEntity.ok(res);
            }
            redirectAttributes.addFlashAttribute("success", msg);
        } catch (IllegalArgumentException ex) {
            if (wantsJson(request, format)) {
                return ResponseEntity.badRequest().body(Map.of("success", false, "message", ex.getMessage()));
            }
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/admin/orders";
    }

    @GetMapping("/orders/delete/{id}")
    public String deleteOrderGet(@PathVariable Long id,
                                 HttpSession session,
                                 RedirectAttributes redirectAttributes) {
        if (!checkAdmin(session)) {
            return "redirect:/auth/login";
        }
        orderService.deleteOrder(id);
        redirectAttributes.addFlashAttribute("success", "Đã xóa đơn hàng #" + id + "!");
        return "redirect:/admin/orders";
    }

    @PostMapping("/orders/delete/{id}")
    public String deleteOrderPost(@PathVariable Long id,
                                  HttpSession session,
                                  RedirectAttributes redirectAttributes) {
        return deleteOrderGet(id, session, redirectAttributes);
    }

    private Double parsePositiveDouble(String raw) {
        if (raw == null || raw.trim().isEmpty()) {
            throw new IllegalArgumentException("Giá bán phải lớn hơn 0!");
        }
        try {
            return Double.parseDouble(raw.trim());
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("Giá bán phải là số hợp lệ lớn hơn 0!");
        }
    }

    private Integer parseInteger(String raw) {
        if (raw == null || raw.trim().isEmpty()) {
            throw new IllegalArgumentException("Số lượng không được để trống!");
        }
        try {
            return Integer.parseInt(raw.trim());
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("Số lượng phải là số nguyên hợp lệ!");
        }
    }
}

package com.bookshop.service;

import com.bookshop.entity.Book;
import com.bookshop.entity.Category;
import com.bookshop.repository.BookRepository;
import com.bookshop.repository.CategoryRepository;
import com.bookshop.repository.OrderItemRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Business service for browsing, searching, validating, and managing books.
 */
@Service
public class BookService {

    private static final Set<String> ALLOWED_IMAGE_EXTENSIONS = Set.of(".jpg", ".jpeg", ".png", ".webp");

    private final BookRepository bookRepository;
    private final CategoryRepository categoryRepository;
    private final OrderItemRepository orderItemRepository;

    @Value("${app.upload.dir:./uploads}")
    private String uploadDir = "./uploads";

    public BookService(BookRepository bookRepository,
                       CategoryRepository categoryRepository,
                       OrderItemRepository orderItemRepository) {
        this.bookRepository = bookRepository;
        this.categoryRepository = categoryRepository;
        this.orderItemRepository = orderItemRepository;
    }

    public List<Book> findLatest8() {
        return bookRepository.findTop8ByOrderByIdDesc();
    }

    public List<Book> findTop5ByCategory(Long categoryId) {
        return bookRepository.findTop5ByCategoryIdOrderByIdDesc(categoryId);
    }

    public List<Book> findByCategory(Long categoryId) {
        return bookRepository.findByCategoryIdOrderByIdDesc(categoryId);
    }

    public Book findById(Long id) {
        if (id == null) {
            throw new IllegalArgumentException("Sách không tồn tại: null");
        }
        return bookRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Sách không tồn tại: " + id));
    }

    public List<Book> findRelatedBooks(Book book) {
        if (book == null || book.getCategory() == null) {
            return List.of();
        }
        return bookRepository.findByCategoryIdAndIdNot(book.getCategory().getId(), book.getId());
    }

    public List<Book> searchBooks(String keyword) {
        if (keyword == null || keyword.trim().isEmpty()) {
            return bookRepository.findAllByOrderByIdDesc();
        }
        return bookRepository.searchByTitleOrAuthor(keyword.trim());
    }

    public Page<Book> findAllPaginated(int page, int size) {
        int safePage = Math.max(0, page);
        int safeSize = size <= 0 ? 5 : size;
        return bookRepository.findAllByOrderByIdAsc(PageRequest.of(safePage, safeSize));
    }

    public long countAll() {
        return bookRepository.count();
    }

    /**
     * Validates book attributes and optional image upload, then persists the book.
     */
    public Book saveBook(Long existingId,
                         String title,
                         String author,
                         Long categoryId,
                         Double price,
                         Integer quantity,
                         String description,
                         String imageUrlInput,
                         MultipartFile imageFile) {
        String cleanTitle = validateText(title, "Tên sách", 2, 255);
        String cleanAuthor = validateText(author, "Tác giả", 2, 255);

        if (categoryId == null) {
            throw new IllegalArgumentException("Vui lòng chọn thể loại sách!");
        }
        Category category = categoryRepository.findById(categoryId)
                .orElseThrow(() -> new IllegalArgumentException("Danh mục không tồn tại: " + categoryId));

        if (price == null || price <= 0) {
            throw new IllegalArgumentException("Giá bán phải lớn hơn 0!");
        }
        if (quantity == null || quantity < 0) {
            throw new IllegalArgumentException("Số lượng không được nhỏ hơn 0!");
        }
        if (description != null && description.length() > 2000) {
            throw new IllegalArgumentException("Mô tả sách tối đa 2000 ký tự!");
        }

        Book book = existingId != null ? findById(existingId) : new Book();
        book.setTitle(cleanTitle);
        book.setAuthor(cleanAuthor);
        book.setCategory(category);
        book.setPrice(price);
        book.setQuantity(quantity);
        book.setDescription(description != null && !description.trim().isEmpty() ? description.trim() : null);

        if (imageFile != null && !imageFile.isEmpty()) {
            String storedPath = storeImageFile(imageFile);
            book.setImageUrl(storedPath);
        } else if (imageUrlInput != null && !imageUrlInput.trim().isEmpty()) {
            validateImageExtension(imageUrlInput.trim());
            book.setImageUrl(imageUrlInput.trim());
        } else if (existingId == null) {
            book.setImageUrl(null);
        }

        return bookRepository.save(book);
    }

    public void deleteBook(Long id) {
        Book book = findById(id);
        if (orderItemRepository.existsByBookId(book.getId())) {
            throw new IllegalStateException("Không thể xóa sách đã có trong đơn hàng!");
        }
        bookRepository.delete(book);
    }

    private String validateText(String raw, String fieldLabel, int minLen, int maxLen) {
        if (raw == null || raw.trim().isEmpty()) {
            throw new IllegalArgumentException("Vui lòng nhập đầy đủ thông tin bắt buộc: " + fieldLabel);
        }
        String trimmed = raw.trim();
        if (trimmed.length() < minLen || trimmed.length() > maxLen) {
            throw new IllegalArgumentException(fieldLabel + " phải có độ dài từ " + minLen + " đến " + maxLen + " ký tự!");
        }
        return trimmed;
    }

    public void validateImageExtension(String filename) {
        String lower = filename.toLowerCase();
        int dotIndex = lower.lastIndexOf('.');
        if (dotIndex < 0) {
            throw new IllegalArgumentException("Định dạng tệp hình ảnh không hợp lệ (chỉ chấp nhận .jpg, .jpeg, .png, .webp)!");
        }
        String ext = lower.substring(dotIndex);
        if (!ALLOWED_IMAGE_EXTENSIONS.contains(ext)) {
            throw new IllegalArgumentException("Định dạng tệp hình ảnh không hợp lệ (chỉ chấp nhận .jpg, .jpeg, .png, .webp)!");
        }
    }

    private String storeImageFile(MultipartFile file) {
        String originalName = file.getOriginalFilename() != null ? file.getOriginalFilename() : "";
        validateImageExtension(originalName);
        String ext = originalName.substring(originalName.lastIndexOf('.')).toLowerCase();
        String newFileName = UUID.randomUUID() + ext;

        try {
            Path uploadPath = Paths.get(uploadDir).toAbsolutePath().normalize();
            Files.createDirectories(uploadPath);
            Path target = uploadPath.resolve(newFileName);
            Files.copy(file.getInputStream(), target, StandardCopyOption.REPLACE_EXISTING);
            return "/uploads/" + newFileName;
        } catch (IOException ex) {
            throw new IllegalStateException("Không thể lưu tệp hình ảnh: " + ex.getMessage(), ex);
        }
    }
}

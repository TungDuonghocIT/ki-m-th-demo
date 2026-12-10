package com.bookshop.config;

import com.bookshop.entity.*;
import com.bookshop.repository.*;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;

@Component
public class DataInitializer implements CommandLineRunner {

    private final UserRepository userRepository;
    private final CategoryRepository categoryRepository;
    private final BookRepository bookRepository;
    private final OrderRepository orderRepository;
    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    public DataInitializer(UserRepository userRepository,
                           CategoryRepository categoryRepository,
                           BookRepository bookRepository,
                           OrderRepository orderRepository) {
        this.userRepository = userRepository;
        this.categoryRepository = categoryRepository;
        this.bookRepository = bookRepository;
        this.orderRepository = orderRepository;
    }

    @Override
    public void run(String... args) {
        if (userRepository.count() > 0 || categoryRepository.count() > 0 || bookRepository.count() > 0) {
            return;
        }

        // 1. Seed Users
        User khanh = new User("khanhnd", passwordEncoder.encode("123456"), "Nguyễn Duy Khánh",
                "khanhnd@gmail.com", "0987654321", "12 Cầu Giấy, Hà Nội", "USER");
        khanh.setCreatedAt(LocalDateTime.of(2026, 9, 15, 9, 0));

        User lanAnh = new User("lananh", passwordEncoder.encode("123456"), "Trần Thị Lan Anh",
                "lananh@gmail.com", "0901234567", "45 Lê Lợi, Quận 1, TP. HCM", "USER");
        lanAnh.setCreatedAt(LocalDateTime.of(2026, 9, 20, 10, 30));

        User vanAnh = new User("user", passwordEncoder.encode("123456"), "Nguyễn Văn Anh",
                "nguyenvananh@gmail.com", "0912345678", "Hà Nội", "USER");
        vanAnh.setCreatedAt(LocalDateTime.of(2026, 9, 25, 14, 15));

        User hoangMinh = new User("minhlh", passwordEncoder.encode("123456"), "Lê Hoàng Minh",
                "minhlh@gmail.com", "0911223344", "88 Nguyễn Trãi, Thanh Xuân, Hà Nội", "USER");
        hoangMinh.setCreatedAt(LocalDateTime.of(2026, 9, 28, 16, 0));

        User phuongThao = new User("thaopp", passwordEncoder.encode("123456"), "Phạm Phương Thảo",
                "thaopp@gmail.com", "0933445566", "32 Trần Hưng Đạo, Đà Nẵng", "USER");
        phuongThao.setCreatedAt(LocalDateTime.of(2026, 9, 29, 11, 0));

        User admin = new User("admin", passwordEncoder.encode("admin123"), "Quản trị viên BOOKSHOP",
                "admin@bookshop.vn", "0123456789", "Hà Nội", "ADMIN");
        admin.setCreatedAt(LocalDateTime.of(2026, 9, 1, 8, 0));

        userRepository.saveAll(List.of(khanh, lanAnh, vanAnh, hoangMinh, phuongThao, admin));

        // 2. Seed Categories (IDs 1..5)
        Category vanHoc = categoryRepository.save(new Category("Văn học",
                "Các tác phẩm văn học kinh điển, tiểu thuyết, truyện ngắn Việt Nam và thế giới."));
        Category kinhTe = categoryRepository.save(new Category("Kinh tế",
                "Sách về quản trị kinh doanh, marketing, khởi nghiệp, tài chính và phát triển doanh nghiệp."));
        Category kyNang = categoryRepository.save(new Category("Kỹ năng",
                "Sách tự phát triển bản thân, kỹ năng sống, giao tiếp và tư duy."));
        Category congNghe = categoryRepository.save(new Category("Công nghệ",
                "Sách về lập trình, trí tuệ nhân tạo, khoa học máy tính và thiết kế."));
        Category thieuNhi = categoryRepository.save(new Category("Thiếu nhi",
                "Truyện tranh, truyện ngụ ngôn và sách giáo dục dành cho trẻ em."));

        // 3. Seed Books (IDs 1..11)
        Book b1 = new Book("Đắc Nhân Tâm", "Dale Carnegie",
                "Đắc nhân tâm (được lòng người) là một cuốn sách nhằm tự giúp bản thân bán chạy nhất từ trước đến nay của Dale Carnegie.",
                86000.0, "/images/covers/dac-nhan-tam.svg", 50, kyNang);

        Book b2 = new Book("Nhà Giả Kim", "Paulo Coelho",
                "Tiểu thuyết kinh điển về hành trình theo đuổi ước mơ và lắng nghe tiếng gọi của trái tim.",
                79000.0, "/images/covers/nha-gia-kim.svg", 12, vanHoc);

        Book b3 = new Book("Tư Duy Nhanh Và Chậm", "Daniel Kahneman",
                "Khám phá hai hệ thống tư duy chi phối mọi quyết định trong cuộc sống và công việc.",
                150000.0, "/images/covers/tu-duy-nhanh-cham.svg", 30, kyNang);

        Book b4 = new Book("Tôi Thấy Hoa Vàng Trên Cỏ Xanh", "Nguyễn Nhật Ánh",
                "Câu chuyện tuổi thơ trong trẻo, giàu cảm xúc tại một làng quê nghèo Việt Nam.",
                125000.0, "/images/covers/hoa-vang-co-xanh.svg", 0, vanHoc);

        // b5 has null description intentionally for TC-DTL-03
        Book b5 = new Book("Clean Code", "Robert C. Martin",
                null,
                350000.0, "/images/covers/clean-code.svg", 25, congNghe);

        Book b6 = new Book("Cha Giàu Cha Nghèo", "Robert Kiyosaki",
                "Những bài học tài chính cá nhân và tư duy đầu tư giúp thay đổi cách nhìn về tiền bạc.",
                99000.0, "/images/covers/cha-giau-cha-ngheo.svg", 40, kinhTe);

        Book b7 = new Book("Quốc Gia Khởi Nghiệp", "Dan Senor",
                "Câu chuyện về nền kinh tế đổi mới sáng tạo và tinh thần khởi nghiệp tại Israel.",
                119000.0, "/images/covers/quoc-gia-khoi-nghiep.svg", 35, kinhTe);

        Book b8 = new Book("Dế Mèn Phiêu Lưu Ký", "Tô Hoài",
                "Tác phẩm văn học thiếu nhi kinh điển của nhà văn Tô Hoài kể về chuyến phiêu lưu đầy thú vị của chú Dế Mèn.",
                55000.0, "/images/covers/de-men.svg", 60, thieuNhi);

        Book b9 = new Book("Mắt Biếc", "Nguyễn Nhật Ánh",
                "Mối tình đơn phương sâu lắng của chàng trai Ngạn dành cho cô bạn thuở nhỏ Hà Lan.",
                110000.0, "/images/covers/mat-biec.svg", 20, vanHoc);

        Book b10 = new Book("Lược Sử Loài Người", "Yuval Noah Harari",
                "Bức tranh toàn cảnh về lịch sử tiến hóa, nhận thức và văn minh của nhân loại.",
                185000.0, "/images/covers/sapiens.svg", 28, kyNang);

        // b11 has null imageUrl intentionally for TC-DTL-04
        Book b11 = new Book("Cấu trúc dữ liệu và giải thuật", "Nguyễn Văn Nguyên",
                "Giáo trình nền tảng về cấu trúc dữ liệu, giải thuật và đánh giá độ phức tạp.",
                100000.0, null, 1, congNghe);

        bookRepository.saveAll(List.of(b1, b2, b3, b4, b5, b6, b7, b8, b9, b10, b11));

        // 4. Seed 4 Orders matching Dashboard KPIs (Total orders = 4, Actual Revenue = 667,000 đ)
        Order o1 = new Order();
        o1.setUser(khanh);
        o1.setOrderDate(LocalDateTime.of(2026, 10, 3, 10, 30));
        o1.setStatus(OrderStatus.PENDING);
        o1.setFullname("Nguyễn Duy Khánh");
        o1.setPhone("0987654321");
        o1.setAddress("12 Cầu Giấy, Hà Nội");
        o1.addItem(new OrderItem(o1, b1, 2, 86000.0));
        o1.setTotalAmount(172000.0);

        Order o2 = new Order();
        o2.setUser(lanAnh);
        o2.setOrderDate(LocalDateTime.of(2026, 10, 2, 15, 45));
        o2.setStatus(OrderStatus.SHIPPING);
        o2.setFullname("Trần Thị Lan Anh");
        o2.setPhone("0901234567");
        o2.setAddress("45 Lê Lợi, Quận 1, TP. HCM");
        o2.addItem(new OrderItem(o2, b9, 1, 110000.0));
        o2.addItem(new OrderItem(o2, b11, 2, 100000.0));
        o2.setTotalAmount(310000.0);

        Order o3 = new Order();
        o3.setUser(hoangMinh);
        o3.setOrderDate(LocalDateTime.of(2026, 10, 1, 9, 15));
        o3.setStatus(OrderStatus.COMPLETED);
        o3.setFullname("Lê Hoàng Minh");
        o3.setPhone("0911223344");
        o3.setAddress("88 Nguyễn Trãi, Thanh Xuân, Hà Nội");
        o3.addItem(new OrderItem(o3, b10, 1, 185000.0));
        o3.setTotalAmount(185000.0);

        Order o4 = new Order();
        o4.setUser(phuongThao);
        o4.setOrderDate(LocalDateTime.of(2026, 9, 30, 18, 20));
        o4.setStatus(OrderStatus.CANCELLED);
        o4.setFullname("Phạm Phương Thảo");
        o4.setPhone("0933445566");
        o4.setAddress("32 Trần Hưng Đạo, Đà Nẵng");
        o4.addItem(new OrderItem(o4, b4, 1, 125000.0));
        o4.setTotalAmount(125000.0);

        orderRepository.saveAll(List.of(o1, o2, o3, o4));
    }
}

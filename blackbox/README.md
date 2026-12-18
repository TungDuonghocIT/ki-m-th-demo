# Kiểm thử hộp đen BOOKSHOP bằng Selenium

Workbook được thiết kế theo cấu trúc hai sheet của `LapZone_Manual_Test_Dashboard.xlsx`:

- `Manual_Test`: chỉ hiển thị bốn cột `Input`, `Output`, `Status`, `Ghi chú thực tế`. Thông tin kỹ thuật Selenium được lưu trong các cột ẩn.
- `Tong_Quan`: bảng số lượng và tỷ lệ PASS / FAILED / PENDING.

Runner đọc các dòng ở `Manual_Test`, thao tác qua Chrome/Selenium trên giao diện ứng dụng, so sánh output thực tế với các quy tắc trong cột ẩn rồi ghi `PASS` hoặc `FAILED` và nội dung thực tế vào workbook kết quả. File mẫu không bị ghi đè.

## Yêu cầu

- JDK 21, Maven và Python 3.9 trở lên.
- Google Chrome đã cài đặt.
- Selenium Manager cần truy cập mạng lần đầu để tải ChromeDriver tương thích.
- Ứng dụng chạy tại `http://localhost:8081` (hoặc URL truyền bằng `--base-url`).
- Dùng database H2 mới để `DataInitializer` tạo tài khoản/sách mẫu. Dữ liệu mẫu được dùng trong test:
  - Khách hàng: `user` / `123456`
  - Quản trị viên: `admin` / `admin123`
  - Sách: `Clean Code`

## Chạy lần đầu

Terminal 1, tại thư mục gốc dự án:

```bash
export JAVA_HOME=$(/usr/libexec/java_home -v 21)
export PATH="$JAVA_HOME/bin:$PATH"
mvn spring-boot:run
```

Chờ ứng dụng báo đã khởi động. Terminal 2:

```bash
python3 -m pip install -r blackbox/requirements.txt
python3 blackbox/run_selenium.py --init-only
python3 blackbox/run_selenium.py
```

Lệnh `--init-only` tạo workbook mẫu `blackbox/Bookshop_BlackBox_Test_Template.xlsx` và bản kết quả ban đầu `blackbox/output/Bookshop_BlackBox_Test_Results.xlsx`. Khi cần tạo lại mẫu với cấu trúc mới, thêm `--rebuild-template`. Lệnh chạy cuối mở Chrome ở chế độ headless, thực thi các test case, in từng `PASS`/`FAILED` ra Terminal và cập nhật workbook kết quả tại:

`blackbox/output/Bookshop_BlackBox_Test_Results.xlsx`

Mở file kết quả bằng Excel để xem sheet `Manual_Test` và `Tong_Quan`. Cột `Ghi chú thực tế` ghi URL, tiêu đề/nội dung quan sát được hoặc thông báo lỗi. Khi một test thất bại, runner lưu screenshot trong `blackbox/output/screenshots/`. Nếu ứng dụng không khởi động hoặc không truy cập được, toàn bộ case sẽ được ghi `FAILED` cùng lỗi khởi động vào workbook thay vì để lại `PENDING`.

Muốn nhìn thấy Chrome đang thao tác:

```bash
python3 blackbox/run_selenium.py --headed
```

Muốn chạy với server ở địa chỉ khác:

```bash
python3 blackbox/run_selenium.py --base-url http://localhost:8081
```

## Chỉnh sửa test case

Trong workbook, `Input` và `Output` là thông tin để người đọc theo dõi. Mỗi test case có dữ liệu chạy và quy tắc so sánh trong các cột kỹ thuật ẩn:

- `URL_PATH_EXACT=/auth/login`
- `URL_PATH_CONTAINS=/order/`
- `TEXT_CONTAINS=Đăng nhập`
- `TEXT_NOT_CONTAINS=Thông báo lỗi`

Có thể kết hợp nhiều điều kiện bằng dấu `;`. Mỗi `Test ID` cần một Selenium handler cùng ID trong `run_selenium.py`; nếu thêm ID chưa được hỗ trợ, runner đánh dấu test thất bại với thông tin lỗi. Status trong workbook kết quả là kết quả so sánh tự động, không phải trạng thái nhập tay.

> Đây là kiểm thử hộp đen qua trình duyệt: Selenium chỉ thao tác với UI và kiểm tra URL/văn bản hiển thị; runner không gọi trực tiếp service/repository. Bộ test dùng H2 và dữ liệu seed, không dùng cho môi trường production.

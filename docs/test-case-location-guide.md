# Hướng dẫn tra cứu các hàm kiểm thử chức năng BOOKSHOP

Tài liệu này giúp tìm nhanh hàm test theo chức năng, hiểu test đang kiểm tra nhánh nào và lần theo hàm xử lý tương ứng trong source code.

> **Lưu ý:** số dòng trong tài liệu phản ánh phiên bản source tại thời điểm ghi. Nếu code được sửa, số dòng có thể thay đổi; tên hàm test là cách tìm ổn định hơn.

## 1. Cách tìm hàm test trong VS Code

### Tìm theo tên file và tên hàm

1. Nhấn **Cmd+P** (Quick Open).
2. Gõ tên file, ví dụ `AuthControllerMvcTest.java`, rồi mở file.
3. Nhấn **Cmd+F** và gõ tên hàm, ví dụ `customerAndAdminLoginRedirectToDifferentDestinations`.
4. Chọn kết quả phù hợp. Mỗi hàm test thường có chú thích `@Test` ngay phía trên.

Nếu chỉ nhớ chức năng chứ không nhớ file, nhấn **Cmd+Shift+F** để tìm toàn workspace với từ khóa như `login`, `register`, `checkout`, `stock` hoặc một phần tên hàm.

### Cách đọc tên hàm

Tên hàm thường diễn đạt điều kiện và kết quả, ví dụ:

`registerRejectsDuplicateUsernameWithoutSaving`

- `register`: chức năng đang kiểm tra.
- `RejectsDuplicateUsername`: trường hợp username đã tồn tại.
- `WithoutSaving`: kết quả mong đợi là không lưu user.

Trong test, đọc các lời gọi `assert...`, `andExpect(...)` và `verify(...)` để biết cụ thể điều gì được xác nhận.

## 2. Cách lần từ test tới source

### MVC test dùng MockMvc

`AuthControllerMvcTest` gửi request giả lập bằng `mockMvc.perform(...)`. Đối chiếu HTTP method và URL với mapping của controller:

- Controller có `@RequestMapping("/auth")`.
- `@PostMapping("/login")` ghép thành `POST /auth/login`.
- Request đó được Spring MVC định tuyến đến `AuthController.processLogin(...)`.
- Trong source, `processLogin` gọi `AuthService.authenticate(...)`.

Đây là test đi qua Spring MVC và ứng dụng được cấu hình, không mở trình duyệt và không gửi HTTP qua mạng thật.

### Controller test gọi trực tiếp

Các test như `AdminControllerTest` tạo controller bằng `new AdminController(...)`, rồi gọi trực tiếp `controller.dashboard(...)` hoặc phương thức tương tự. Controller chạy thật, còn các service được thay bằng mock.

Kiểu test này kiểm tra logic controller, nhưng không kiểm tra Spring ánh xạ URL hay bind request parameters.

### Service test gọi trực tiếp

Các test như `AuthServiceTest` gọi thẳng `authService.register(...)` hoặc `authService.authenticate(...)`. Service chạy thật; repository thường là mock để tập trung kiểm tra quy tắc nghiệp vụ mà không cần database thật.

### Dấu hiệu kiểm chứng trong code

- `mockMvc.perform(...)`: request đi qua Spring MVC.
- `new ...Controller(...)` và `controller.someMethod(...)`: gọi controller trực tiếp.
- `@Mock`, `@InjectMocks`, `mock(...)`, `when(...)`: có dependency giả lập.
- `assert...` / `andExpect(...)`: kiểm tra kết quả.
- `verify(...)`: kiểm tra dependency có được gọi hay không.

## 3. Danh mục test theo chức năng

Đường dẫn trong bảng là tương đối từ thư mục `docs/`.

### 3.1. Xác thực: đăng nhập, đăng ký, đăng xuất

| Test file và vị trí | Hàm test | Kịch bản/kết quả kiểm tra | Source liên quan |
|---|---|---|---|
| [AuthControllerMvcTest.java:30](../src/test/java/com/bookshop/controller/AuthControllerMvcTest.java#L30) | `loginPageRendersAfterSuccessfulRegistrationRedirect` | Mở trang đăng nhập với cờ đăng ký thành công; kiểm tra view và thông báo | `AuthController.showLoginForm` |
| [AuthControllerMvcTest.java:40](../src/test/java/com/bookshop/controller/AuthControllerMvcTest.java#L40) | `loginPageDoesNotShowSuccessMessageWithoutSuccessFlag` | Không hiện thông báo thành công nếu cờ không phải `true` | `AuthController.showLoginForm` |
| [AuthControllerMvcTest.java:48](../src/test/java/com/bookshop/controller/AuthControllerMvcTest.java#L48) | `registerPageRendersForm` | Trang đăng ký render form có trường xác nhận mật khẩu | `AuthController.showRegisterForm` |
| [AuthControllerMvcTest.java:56](../src/test/java/com/bookshop/controller/AuthControllerMvcTest.java#L56) | `successfulRegistrationRedirectsToLoginWithSuccessMessage` | `POST /auth/register` thành công; chuyển tới trang đăng nhập | `AuthController.processRegister` → `AuthService.register` |
| [AuthControllerMvcTest.java:74](../src/test/java/com/bookshop/controller/AuthControllerMvcTest.java#L74) | `invalidRegistrationRendersFormWithError` | Mật khẩu xác nhận không khớp; trả lại form kèm lỗi | `AuthController.processRegister` → `AuthService.register` |
| [AuthControllerMvcTest.java:89](../src/test/java/com/bookshop/controller/AuthControllerMvcTest.java#L89) | `registrationRejectsMissingRequiredFields` | Thiếu trường bắt buộc; đăng ký bị từ chối | `AuthController.processRegister` → `AuthService.register` |
| [AuthControllerMvcTest.java:101](../src/test/java/com/bookshop/controller/AuthControllerMvcTest.java#L101) | `registrationRejectsAnExistingUsername` | Username đã có; không tạo tài khoản trùng | `AuthController.processRegister` → `AuthService.register` |
| [AuthControllerMvcTest.java:118](../src/test/java/com/bookshop/controller/AuthControllerMvcTest.java#L118) | `invalidLoginRendersLoginFormWithError` | Sai thông tin đăng nhập; render lại form và báo lỗi | `AuthController.processLogin` → `AuthService.authenticate` |
| [AuthControllerMvcTest.java:131](../src/test/java/com/bookshop/controller/AuthControllerMvcTest.java#L131) | `customerAndAdminLoginRedirectToDifferentDestinations` | USER và ADMIN đăng nhập thành công; kiểm tra redirect và session | `AuthController.processLogin` → `AuthService.authenticate` |
| [AuthControllerMvcTest.java:154](../src/test/java/com/bookshop/controller/AuthControllerMvcTest.java#L154) | `logoutInvalidatesExistingSessionAndRedirectsHome` | Đăng xuất khi có session; session bị vô hiệu hóa | `AuthController.logout` |
| [AuthControllerMvcTest.java:166](../src/test/java/com/bookshop/controller/AuthControllerMvcTest.java#L166) | `logoutWithoutSessionStillRedirectsHome` | Đăng xuất khi chưa có session; vẫn redirect về trang chủ | `AuthController.logout` |
| [AuthServiceTest.java:28](../src/test/java/com/bookshop/service/AuthServiceTest.java#L28) | `registerTrimsProfileDataHashesPasswordAndAssignsUserRole` | Trim dữ liệu, mã hóa mật khẩu, gán role USER và lưu user | `AuthService.register` |
| [AuthServiceTest.java:46](../src/test/java/com/bookshop/service/AuthServiceTest.java#L46) | `registerRejectsMissingRequiredFieldsBeforeRepositoryAccess` | Trường bắt buộc trống; repository không được gọi | `AuthService.register` |
| [AuthServiceTest.java:55](../src/test/java/com/bookshop/service/AuthServiceTest.java#L55) | `registerRejectsMismatchedPasswordsBeforeRepositoryAccess` | Mật khẩu xác nhận khác; repository không được gọi | `AuthService.register` |
| [AuthServiceTest.java:64](../src/test/java/com/bookshop/service/AuthServiceTest.java#L64) | `registerRejectsDuplicateUsernameWithoutSaving` | Username trùng; không lưu user | `AuthService.register` |
| [AuthServiceTest.java:75](../src/test/java/com/bookshop/service/AuthServiceTest.java#L75) | `authenticateReturnsUserWhenPasswordMatches` | Mật khẩu hợp lệ trả về user tương ứng | `AuthService.authenticate` |
| [AuthServiceTest.java:84](../src/test/java/com/bookshop/service/AuthServiceTest.java#L84) | `authenticateRejectsBlankCredentials` | Từ chối thông tin đăng nhập trống | `AuthService.authenticate` |
| [AuthServiceTest.java:93](../src/test/java/com/bookshop/service/AuthServiceTest.java#L93) | `authenticateRejectsUnknownUsernameAndWrongPassword` | Từ chối username không tồn tại hoặc mật khẩu sai | `AuthService.authenticate` |

`AuthControllerMvcTest` kiểm tra luồng request/response MVC. `AuthServiceTest` kiểm tra trực tiếp quy tắc nghiệp vụ của service. Hai file kiểm tra các tầng khác nhau của cùng chức năng xác thực.

### 3.2. Trang chủ, tìm kiếm và chi tiết sách

| Test file và vị trí | Hàm test | Kịch bản/kết quả kiểm tra | Source liên quan |
|---|---|---|---|
| [HomeControllerTest.java:22](../src/test/java/com/bookshop/controller/HomeControllerTest.java#L22) | `homeShowsLatestBooksAndOnlyCategoriesWithBooks` | Trang chủ hiển thị sách mới và chỉ các danh mục có sách | `HomeController.home` → `BookService.findLatest8`, `CategoryService.findAll`, `BookService.findTop5ByCategory` |
| [HomeControllerTest.java:42](../src/test/java/com/bookshop/controller/HomeControllerTest.java#L42) | `searchPreservesKeywordAndDelegatesNormalizedSearch` | Tìm kiếm chuyển từ khóa cho service và đưa kết quả vào model | `HomeController.search` → `BookService.searchBooks` |
| [HomeControllerTest.java:56](../src/test/java/com/bookshop/controller/HomeControllerTest.java#L56) | `categoryPageLoadsBooksForTheResolvedCategory` | Tìm danh mục rồi tải sách thuộc danh mục đó | `HomeController.category` → `CategoryService.findById`, `BookService.findByCategory` |
| [BookControllerTest.java:19](../src/test/java/com/bookshop/controller/BookControllerTest.java#L19) | `bookDetailLoadsBookAndRelatedRecommendations` | Chi tiết sách có sách chính và danh sách gợi ý | `BookController.bookDetail` → `BookService.findById`, `BookService.findRelatedBooks` |

Các test controller này gọi phương thức controller trực tiếp; chúng không gửi GET request qua Spring MVC.

### 3.3. Giỏ hàng

| Test file và vị trí | Hàm test | Kịch bản/kết quả kiểm tra | Source liên quan |
|---|---|---|---|
| [CartControllerTest.java:25](../src/test/java/com/bookshop/controller/CartControllerTest.java#L25) | `viewingCartInitializesSessionAndCalculatesTotal` | Tạo giỏ rỗng trong session và hiển thị tổng tiền | `CartController.viewCart` → `CartService.calculateTotal` |
| [CartControllerTest.java:35](../src/test/java/com/bookshop/controller/CartControllerTest.java#L35) | `addingBookPersistsCartAndShowsStockWarningWhenCapped` | Thêm sách, giới hạn theo tồn kho và hiện cảnh báo | `CartController.addToCart` → `BookService.findById`, `CartService.addToCart` |
| [CartControllerTest.java:49](../src/test/java/com/bookshop/controller/CartControllerTest.java#L49) | `addErrorsAreReturnedAsFlashMessagesAndCartCanBeRemovedOrCleared` | Thêm sách lỗi, xóa sách và làm trống giỏ | `CartController.addToCart`, `removeItemPost` → `removeItemGet`, `clearCartPost` → `clearCartGet` |
| [CartServiceTest.java:17](../src/test/java/com/bookshop/service/CartServiceTest.java#L17) | `addsItemAndCapsQuantityAtAvailableStock` | Thêm mặt hàng, giới hạn số lượng theo kho, tính tổng | `CartService.addToCart`, `calculateTotal`, `calculateTotalCount` |
| [CartServiceTest.java:31](../src/test/java/com/bookshop/service/CartServiceTest.java#L31) | `mergesExistingItemAndRefreshesPriceAndStock` | Gộp mặt hàng cùng sách và cập nhật giá/tồn kho | `CartService.addToCart` |
| [CartServiceTest.java:45](../src/test/java/com/bookshop/service/CartServiceTest.java#L45) | `rejectsInvalidInputsAndOutOfStockBooks` | Từ chối giỏ/sách/số lượng không hợp lệ hoặc hết hàng | `CartService.addToCart` |
| [CartServiceTest.java:53](../src/test/java/com/bookshop/service/CartServiceTest.java#L53) | `updatesRemovesAndClearsCartItems` | Cập nhật, xóa mặt hàng, làm trống và tính số lượng | `CartService.updateQuantity`, `removeItem`, `clearCart`, `calculateTotalCount` |

### 3.4. Thanh toán và đơn hàng

| Test file và vị trí | Hàm test | Kịch bản/kết quả kiểm tra | Source liên quan |
|---|---|---|---|
| [OrderControllerTest.java:26](../src/test/java/com/bookshop/controller/OrderControllerTest.java#L26) | `checkoutRequiresLoginAndANonEmptyCart` | Checkout yêu cầu đã đăng nhập và giỏ không rỗng | `OrderController.showCheckout` |
| [OrderControllerTest.java:35](../src/test/java/com/bookshop/controller/OrderControllerTest.java#L35) | `checkoutShowsShippingDetailsAndSuccessfulOrderClearsCart` | Hiển thị thông tin giao hàng; đặt thành công thì xóa giỏ và redirect | `OrderController.showCheckout`, `processCheckout` → `OrderService.createOrder`, `CartService.clearCart` |
| [OrderControllerTest.java:58](../src/test/java/com/bookshop/controller/OrderControllerTest.java#L58) | `checkoutValidationErrorsKeepCartAndShowErrorView` | Lỗi dữ liệu checkout giữ giỏ và trả lại view lỗi | `OrderController.processCheckout` → `OrderService.createOrder` |
| [OrderControllerTest.java:76](../src/test/java/com/bookshop/controller/OrderControllerTest.java#L76) | `orderHistoryAndDetailAreScopedToTheLoggedInUser` | Chưa đăng nhập bị chuyển tới login; chi tiết đơn bị từ chối thì về trang chủ | `OrderController.orderHistory`, `orderDetail` |
| [OrderServiceTest.java:34](../src/test/java/com/bookshop/service/OrderServiceTest.java#L34) | `createsOrderAndDeductsStockUsingCurrentBookPrice` | Tạo đơn, dùng giá hiện tại và trừ tồn kho | `OrderService.createOrder` |
| [OrderServiceTest.java:56](../src/test/java/com/bookshop/service/OrderServiceTest.java#L56) | `rejectsMissingUserCartShippingDataAndInvalidPhone` | Từ chối user/giỏ/thông tin giao hàng/số điện thoại không hợp lệ | `OrderService.createOrder` |
| [OrderServiceTest.java:72](../src/test/java/com/bookshop/service/OrderServiceTest.java#L72) | `rejectsUnavailableBooksAndInvalidQuantitiesWithoutSavingOrder` | Từ chối sách không tồn tại/hết hàng; không lưu đơn | `OrderService.createOrder` |
| [OrderServiceTest.java:88](../src/test/java/com/bookshop/service/OrderServiceTest.java#L88) | `enforcesOrderOwnershipAndAllowsOwnerOrAdmin` | Chủ đơn và ADMIN được xem; user khác bị từ chối | `OrderService.getOrderForUser` |
| [OrderServiceTest.java:104](../src/test/java/com/bookshop/service/OrderServiceTest.java#L104) | `updatesStatusAndCalculatesRevenueExcludingCancelledOrders` | Cập nhật trạng thái và loại đơn hủy khỏi doanh thu | `OrderService.updateOrderStatus`, `calculateActualRevenueFromList`, `getActualRevenue` |

### 3.5. Chức năng quản trị

| Test file và vị trí | Hàm test | Kịch bản/kết quả kiểm tra | Source liên quan |
|---|---|---|---|
| [AdminControllerTest.java:41](../src/test/java/com/bookshop/controller/AdminControllerTest.java#L41) | `dashboardRequiresAdminAndDisplaysCountsForAdministrators` | Không có quyền admin bị redirect; admin thấy số sách/đơn/doanh thu | `AdminController.dashboard` → `BookService.countAll`, `OrderService.countAll`, `getActualRevenue` |
| [AdminControllerTest.java:56](../src/test/java/com/bookshop/controller/AdminControllerTest.java#L56) | `categoryCreationHandlesSuccessAndValidationFailure` | Tạo danh mục thành công hoặc trả form với lỗi xác thực | `AdminController.createCategory` → `CategoryService.saveCategory` |
| [AdminControllerTest.java:73](../src/test/java/com/bookshop/controller/AdminControllerTest.java#L73) | `bookJsonApiRejectsNonAdminsAndCreatesValidatedBooks` | API tạo sách từ chối non-admin, tạo sách hợp lệ và trả lỗi dữ liệu sai | `AdminController.createBookApi` → `BookService.saveBook` |
| [AdminControllerTest.java:101](../src/test/java/com/bookshop/controller/AdminControllerTest.java#L101) | `customerListingReturnsJsonDtoForTheRequestedPage` | Tìm khách hàng và trả JSON phân trang | `AdminController.listCustomers` → `CustomerService.searchCustomers` |
| [AdminControllerTest.java:121](../src/test/java/com/bookshop/controller/AdminControllerTest.java#L121) | `statusUpdateReturnsJsonSuccessOrValidationError` | Cập nhật trạng thái thành công hoặc trả lỗi JSON | `AdminController.updateOrderStatus` → `OrderService.updateOrderStatus` |
| [AdminControllerTest.java:141](../src/test/java/com/bookshop/controller/AdminControllerTest.java#L141) | `exportJsonReturnsRevenueSummaryWithoutGeneratingWorkbook` | Xuất dạng JSON có doanh thu; nhánh này không tạo workbook Excel | `AdminController.exportExcel` → `OrderService.findAllOrders`, `getActualRevenue` |

Các test trong `AdminControllerTest` gọi trực tiếp phương thức controller. Chúng không tự động kiểm tra mapping URL `/admin/...`.

### 3.6. Service nghiệp vụ khác

| Test file và vị trí | Hàm test | Kịch bản/kết quả kiểm tra |
|---|---|---|
| [BookServiceTest.java:37](../src/test/java/com/bookshop/service/BookServiceTest.java#L37) | `delegatesBrowseSearchAndPaginationQueries` | Tìm kiếm, danh sách mới nhất và phân trang; kiểm tra repository được gọi với tham số phù hợp |
| [BookServiceTest.java:54](../src/test/java/com/bookshop/service/BookServiceTest.java#L54) | `looksUpBooksAndRelatedBooksSafely` | Tìm sách, sách liên quan và xử lý ID/null không hợp lệ |
| [BookServiceTest.java:70](../src/test/java/com/bookshop/service/BookServiceTest.java#L70) | `savesValidatedBookAndTrimsTextFields` | Trim và lưu trường sách hợp lệ |
| [BookServiceTest.java:87](../src/test/java/com/bookshop/service/BookServiceTest.java#L87) | `rejectsInvalidBookFieldsAndUnsupportedImageTypes` | Từ chối tên, danh mục, giá, số lượng hoặc loại ảnh sai |
| [BookServiceTest.java:104](../src/test/java/com/bookshop/service/BookServiceTest.java#L104) | `refusesToDeleteBooksThatHaveBeenOrdered` | Không xóa sách đã xuất hiện trong đơn |
| [CategoryServiceTest.java:29](../src/test/java/com/bookshop/service/CategoryServiceTest.java#L29) | `trimsCategoryFieldsBeforeSaving` | Trim tên/mô tả danh mục và lưu |
| [CategoryServiceTest.java:39](../src/test/java/com/bookshop/service/CategoryServiceTest.java#L39) | `rejectsBlankCategoryNames` | Từ chối tên danh mục rỗng |
| [CategoryServiceTest.java:46](../src/test/java/com/bookshop/service/CategoryServiceTest.java#L46) | `deletesOnlyCategoriesWithoutBooks` | Chỉ xóa danh mục không có sách |
| [CategoryServiceTest.java:61](../src/test/java/com/bookshop/service/CategoryServiceTest.java#L61) | `reportsMissingCategoryIds` | Báo lỗi khi ID danh mục null/không tồn tại |
| [CustomerServiceTest.java:29](../src/test/java/com/bookshop/service/CustomerServiceTest.java#L29) | `searchesByRoleOrKeywordWithSafePagination` | Tìm theo role hoặc từ khóa; chuẩn hóa tham số phân trang |
| [ExcelExportServiceTest.java:19](../src/test/java/com/bookshop/service/ExcelExportServiceTest.java#L19) | `exportsOrderRowsAndRevenueSummaryAsAnXlsxWorkbook` | Đọc workbook sinh ra, kiểm tra header, dòng đơn hàng và tổng doanh thu |
| [ExcelExportServiceTest.java:44](../src/test/java/com/bookshop/service/ExcelExportServiceTest.java#L44) | `exportsAnEmptyReportWithoutFailing` | Tạo báo cáo khi danh sách đơn trống/null |

## 4. Ví dụ trả lời khi được hỏi

### “Test đăng nhập thành công nằm ở đâu?”

> “Trong `AuthControllerMvcTest.java`, hàm `customerAndAdminLoginRedirectToDifferentDestinations`, khoảng dòng 131. Test gửi `POST /auth/login` bằng MockMvc, kiểm tra redirect và session. Mapping dẫn tới `AuthController.processLogin`, hàm này gọi `AuthService.authenticate`.”

### “Test logic đăng nhập nằm ở đâu?”

> “Trong `AuthServiceTest.java`, `authenticateReturnsUserWhenPasswordMatches` kiểm tra thông tin đúng; `authenticateRejectsBlankCredentials` và `authenticateRejectsUnknownUsernameAndWrongPassword` kiểm tra các trường hợp sai. Các test gọi trực tiếp `AuthService.authenticate` và dùng repository giả.”

### “Test đăng ký nằm ở đâu?”

> “Luồng đăng ký MVC thành công là `successfulRegistrationRedirectsToLoginWithSuccessMessage` trong `AuthControllerMvcTest.java`, khoảng dòng 56. Các trường hợp sai nằm trong cùng file. Quy tắc đăng ký ở service được kiểm tra riêng trong `AuthServiceTest.java` bằng các hàm bắt đầu `register...`.”

Không cần học thuộc mọi tên. Hãy nhớ **từ khóa chức năng**, mở file test, tìm tên hàm có từ khóa đó, rồi xác định loại test bằng `mockMvc.perform`, `controller.method(...)` hoặc `service.method(...)`.

## 5. Phạm vi và giới hạn cần trình bày chính xác

- Có 56 phương thức test được liệt kê ở trên; các phương thức helper như `uniqueUsername`, `adminSession`, `book` và `user` không phải test vì không có `@Test`.
- Test controller gọi trực tiếp kiểm tra xử lý controller, nhưng không xác nhận route HTTP. Trong các test hiện liệt kê, `AuthControllerMvcTest` là nhóm gửi request qua MockMvc.
- Các test dùng Mockito mock service/repository không kiểm tra database hoặc hệ thống bên ngoài thật. `AuthControllerMvcTest` là ngoại lệ đáng chú ý: chạy Spring context với H2.
- “Có test cho chức năng” không có nghĩa mọi nhánh hoặc mọi endpoint của chức năng đó đều đã được kiểm thử. Cần đọc đúng assertion trong test để nói chính xác phạm vi.

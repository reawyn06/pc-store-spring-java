# PC Store

[Tiếng Việt](README.md) · [Tiếng Anh](README.en.md)

Website bán PC ráp sẵn, linh kiện và phụ kiện; quản trị sản phẩm, tài khoản, đơn hàng, kho và thống kê. **Database đã chốt là MySQL.**

## 1. Công nghệ và yêu cầu

- JDK 17 trở lên, có `java` và `javac` trong PATH.
- Spring Boot 4.1.1 theo `pom.xml`; Thymeleaf, Bootstrap, Spring Security, Spring Data JPA.
- MySQL 8.x, khuyến nghị 8.0 trở lên; MySQL Workbench hoặc MySQL CLI để chạy script.
- Maven Wrapper đã có trong project, không bắt buộc cài Maven riêng. Lần đầu cần Internet để tải Maven và dependencies.
- Node.js 18+ nếu chạy các bài kiểm tra JavaScript; không cần `npm install`.
- IntelliJ IDEA là lựa chọn IDE; có thể chạy bằng terminal.

Kiểm tra công cụ:

```text
java -version
javac -version
node --version
```

## 2. Cấu trúc source

```text
Website_MayTinh/
  README.md                 Hướng dẫn tiếng Việt
  README.en.md              English guide
  pom.xml                   Cấu hình Maven
  mvnw / mvnw.cmd           Maven Wrapper
  .mvn/                     Cấu hình wrapper
  src/main/java/            Controller, Service, Repository, Entity, DTO, Config, Network
  src/main/resources/       application.properties, templates, CSS, JS, ảnh, font
  src/test/                 Kiểm thử Spring và cấu hình H2 test
  tests/                    Các bài kiểm tra Java/JavaScript độc lập
  scripts/                  Lệnh chạy các bài kiểm tra độc lập
  database/                 Schema, dữ liệu sản phẩm và migration MySQL
```

Mở thư mục có `pom.xml` trong IntelliJ. Mọi lệnh bên dưới chạy từ thư mục này. Thư mục `target/` và ảnh upload phát sinh khi chạy không được đóng gói như source. Ảnh tĩnh dùng trong giao diện vẫn nằm trong `src/main/resources/static/`.

## 3. Tạo hoặc cập nhật database

### Database mới, trống

Chạy các script đánh số từ 01 đến 10 trong thư mục [database](database) theo thứ tự. Script 01 tạo cấu trúc MySQL, các script 02–09 nạp dữ liệu mẫu và script 10 kiểm tra kết quả.

### Database đã có dữ liệu

Sao lưu database và chạy [migration nghiệp vụ](database/migrate_order_warehouse_workflows.sql) một lần nếu database chưa có bảng order_approval_lock. Migration giữ lịch sử phiếu nhập cũ ở trạng thái đã nhận và thêm cột lưu lý do hủy, thông tin vận chuyển và thời điểm nhận hàng.

## 4. Cấu hình và chạy

Cấu hình mặc định kết nối `jdbc:mysql://localhost:3306/computer_store_db`. Không đưa mật khẩu database/mail thật vào Git. Các biến môi trường được đặt cho tiến trình chạy website.

| Biến môi trường | Ý nghĩa |
|---|---|
| `DB_USER` | Tài khoản MySQL; mặc định `root` |
| `DB_PASSWORD` | Mật khẩu MySQL; mặc định trống |
| `SPRING_DATASOURCE_URL` | Ghi đè URL nếu đổi host, port hoặc database |
| `STORE_ADMIN_PASSWORD` | Mật khẩu tạo tài khoản `admin` khi tài khoản đó chưa tồn tại |
| `APP_BASE_URL` | Địa chỉ công khai dùng trong liên kết email; mặc định `http://localhost:8080` |
| `APP_INVENTORY_TCP_ENABLED` | Bật/tắt dịch vụ TCP, mặc định `true` |
| `APP_INVENTORY_TCP_PORT` | Cổng TCP nội bộ, mặc định `9091` |

### Windows PowerShell

```powershell
$env:DB_USER = "root"
$env:DB_PASSWORD = Read-Host "Mật khẩu MySQL"
$env:STORE_ADMIN_PASSWORD = Read-Host "Mật khẩu tạo admin nếu chưa có"
.\mvnw.cmd spring-boot:run
```

### macOS/Linux — Bash

```bash
export DB_USER=root
read -rsp 'MySQL password: ' DB_PASSWORD
export DB_PASSWORD
printf '\n'
read -rsp 'Initial admin password (if not created): ' STORE_ADMIN_PASSWORD
export STORE_ADMIN_PASSWORD
printf '\n'
bash mvnw spring-boot:run
```

Hoặc thêm các biến tương ứng vào IntelliJ → Run → Edit Configurations → Environment variables và chạy `WebsiteMayTinhApplication`.

Mở `http://localhost:8080`. Khách đăng ký tại `/register`. Đăng nhập admin bằng tên `admin` và mật khẩu khởi tạo. Nếu đã có admin, biến `STORE_ADMIN_PASSWORD` **không đổi mật khẩu hiện tại**. Dừng tiến trình đang chạy trước khi khởi động lại để tránh trùng cổng 8080/9091.

### Email tùy chọn

Ứng dụng bật email đơn hàng khi đã cấu hình địa chỉ gửi. Đặt APP_ORDER_EMAIL=false để tắt hoặc SMTP_FROM nếu địa chỉ gửi khác tài khoản SMTP. Để dùng Gmail SMTP, đặt:

```text
SMTP_HOST=smtp.gmail.com
SMTP_PORT=587
SMTP_USER=<địa chỉ Gmail gửi thư>
SMTP_PASSWORD=<mật khẩu ứng dụng Google>
APP_ORDER_EMAIL=true
```

Mật khẩu SMTP là mật khẩu ứng dụng, không phải mật khẩu đăng nhập Gmail. Đừng gửi hoặc commit mật khẩu. Nếu giữ `application.properties` đang chạy trên máy, giữ nguyên cấu hình mail/database của bạn. Nên tăng timeout SMTP trong cấu hình nếu kết nối chậm.

Ảnh upload giới hạn 5 MB; tổng request 8 MB; `server.tomcat.max-part-count=200` cho form nhiều thuộc tính. Không bỏ các cấu hình này khi chép file properties từ bản cũ.

## 5. Luồng chức năng chính

- Catalog: tìm tên/SKU, lọc, sắp xếp, phân trang, xem chi tiết, thêm vào giỏ.
- Build PC: 10 nhóm linh kiện chính được kiểm tra tương thích; 9 nhóm bổ sung chỉ cộng tiền/số lượng. Xuất Excel, lưu 5 cấu hình trong trình duyệt, thêm cấu hình thành nhóm trong giỏ.
- Thanh toán: đăng nhập để đặt hàng COD; xem lịch sử và hủy đơn đang chờ theo điều kiện.
- Admin: quản lý sản phẩm/danh mục/thuộc tính, tài khoản/quyền; đơn hàng, nhập kho, nhà cung cấp và thống kê.
- Xác nhận đơn trừ kho, hủy đơn đã trừ kho sẽ hoàn kho theo luồng trạng thái. Giỏ hàng có đồng bộ; cập nhật tồn kho dùng transaction/khóa JPA.
- Nhập kho: lập phiếu, đối chiếu mã sản phẩm và số lượng thực nhận rồi mới xác nhận cộng tồn.
- Giao hàng: nhập đơn vị vận chuyển và mã vận đơn khi bàn giao, xác nhận đã giao hoặc đã trả hàng về kho.
- Tự chọn cấu hình: nhập ngân sách để tìm bộ PC còn hàng, tổng giá không vượt ngân sách và không có xung đột theo quy tắc hiện có.
- Nếu các đơn đang chờ tranh cùng lượng tồn, đơn được duyệt trước trừ kho. Đơn bị thiếu vì lần duyệt này chuyển sang đã hủy, hiện lý do trong lịch sử mua hàng và gửi email nếu đã cấu hình SMTP.
- Tra cứu tồn kho TCP song song, xem luồng xử lý và thời gian phản hồi: `/admin/inventory-network` hoặc menu admin.

VNPAY chưa tích hợp; nâng cấp linh kiện ngay trong trang chi tiết PC và xuất PDF báo giá không thuộc chức năng đã hoàn tất. Tài liệu báo cáo cần phản ánh đúng phạm vi COD/Excel hiện có.

## 6. Chạy TCP client riêng

Website phải đang chạy và MySQL kết nối được. Chọn một SKU thật trong Admin → Sản phẩm. TCP chỉ lắng nghe `127.0.0.1`, dành cho các tiến trình trên cùng máy; web dùng 8080, TCP mặc định 9091.

Biên dịch các lớp thuần Java, không cần dependencies Spring:

```text
javac -encoding UTF-8 -d target/tcp-client src/main/java/com/example/website_maytinh/network/StockTcpServer.java src/main/java/com/example/website_maytinh/network/StockTcpClient.java
java -cp target/tcp-client com.example.website_maytinh.network.StockTcpClient THNS-1062950403 9091
```

Thay mã ví dụ bằng SKU hiện có. Nếu đổi cổng trong website, truyền cùng cổng cho client. Có thể chạy nhiều terminal cùng lúc, hoặc chạy `StockTcpClient.main()` từ IntelliJ với Program arguments: `SKU 9091`.

Phản hồi `OK` chứa SKU/tên/tồn kho/giá; `NOT_FOUND` nghĩa là SKU không có. Server có 4 worker, queue giới hạn, timeout và đóng tài nguyên.

## 7. Kiểm tra và đóng gói

### Kiểm thử Spring/build Maven

```powershell
.\mvnw.cmd verify
```

```bash
bash mvnw verify
```

Profile test dùng H2, không xác minh tương đương MySQL thực tế. `verify` chưa tự chạy toàn bộ các chương trình `main` trong thư mục `tests/`.

### Chạy đủ 7 bộ kiểm tra độc lập

Windows PowerShell:

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File scripts/run-checks.ps1
```

macOS/Linux:

```bash
bash scripts/run-checks.sh
```

Script kiểm tra công cụ, biên dịch ra `target/standalone-checks`, chạy 4 bài Java (rules cơ bản, nâng cao, phụ kiện, TCP) và 3 bài JavaScript (Catalog, trạng thái Build PC, carousel). TCP test dùng dữ liệu tra cứu giả lập; không thay cho test tranh chấp kho hoặc client kết nối database thật.

Sau khi `verify` thành công, JAR tạo tại `target/Website_MayTinh-0.0.1-SNAPSHOT.jar`. Chạy bằng `java -jar target/Website_MayTinh-0.0.1-SNAPSHOT.jar` với cùng biến môi trường. Không chạy JAR và IDE đồng thời trên cùng cổng.



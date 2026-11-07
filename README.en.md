# PC Store

[Vietnamese](README.md) · [English](README.en.md)

A storefront for prebuilt PCs, components and accessories, with product, account, order, inventory and sales administration. **The selected database is MySQL.**

## 1. Requirements and stack

- JDK 17 or later, with both `java` and `javac` on PATH.
- Spring Boot 4.1.1 as declared in `pom.xml`; Thymeleaf, Bootstrap, Spring Security and Spring Data JPA.
- MySQL 8.x, preferably 8.0 or later; MySQL Workbench or the MySQL CLI to run SQL scripts.
- Maven Wrapper is included; a separate Maven installation is optional. The first run needs Internet access to download Maven and dependencies.
- Node.js 18+ for standalone JavaScript checks; no `npm install` required.
- IntelliJ IDEA is optional; command-line execution is supported.

Check the tools:

```text
java -version
javac -version
node --version
```

## 2. Project structure

```text
Website_MayTinh/
  README.md                 Language selector
  README.vi.md              Vietnamese guide
  README.en.md              English guide
  pom.xml                   Maven configuration
  mvnw / mvnw.cmd           Maven Wrapper
  .mvn/                     Wrapper configuration
  src/main/java/            Controller, Service, Repository, Entity, DTO, Config, Network
  src/main/resources/       application.properties, templates, CSS, JS, images, fonts
  src/test/                 Spring tests and H2 test configuration
  tests/                    Standalone Java and JavaScript checks
  scripts/                  Standalone test runners
  database/                 MySQL schema, catalog data and migration
```

Open the directory containing `pom.xml`. Run all commands below from that directory. Generated `target/` files and runtime uploads are not included as source. Static interface images remain under `src/main/resources/static/`.

## 3. Database setup

### New, empty database

Run these files in order using MySQL Workbench or the MySQL CLI:

1. `database/01_computer_store_db_mysql.sql`
2. `database/02_build_pc_attributes.sql`

The first script creates `computer_store_db`, tables and the 157-product catalog. The second adds technical attributes matched by SKU. Do not run the initialization scripts over a database containing existing orders.

### Existing Build PC / integrated database

- Back up the database before schema changes.
- If the catalog and attributes already exist, do not reimport the two initialization scripts.
- If the password-reset columns are missing, use `database/03_integrate_existing.sql`.
- If those columns already exist, no further migration is needed. The migration checks for existing columns; read it before running it.
- `database/research/` contains earlier verification SQL references, not required installation steps.

The current seed is not a complete demonstration dataset for every business table. Orders, imports and suppliers are created while using the application. This source normalization does not add seed records to those tables.

## 4. Configuration and startup

The default URL is `jdbc:mysql://localhost:3306/computer_store_db`. Keep real database and email passwords out of Git. Environment variables must be available to the website process.

| Variable | Purpose |
|---|---|
| `DB_USER` | MySQL user, default `root` |
| `DB_PASSWORD` | MySQL password, empty by default |
| `SPRING_DATASOURCE_URL` | Override host, port or database in the JDBC URL |
| `STORE_ADMIN_PASSWORD` | Create the initial `admin` account if it does not already exist |
| `APP_BASE_URL` | Public base URL for email links, default `http://localhost:8080` |
| `APP_INVENTORY_TCP_ENABLED` | Enable/disable the internal TCP service, default `true` |
| `APP_INVENTORY_TCP_PORT` | Internal TCP port, default `9091` |

### Windows PowerShell

```powershell
$env:DB_USER = "root"
$env:DB_PASSWORD = Read-Host "MySQL password"
$env:STORE_ADMIN_PASSWORD = Read-Host "Initial admin password, if not created"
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

Alternatively, add the environment variables to IntelliJ → Run → Edit Configurations → Environment variables, then run `WebsiteMayTinhApplication`.

Open `http://localhost:8080`. Customers register at `/register`. Sign in as `admin` using the initial password. If the admin account already exists, `STORE_ADMIN_PASSWORD` **does not reset its password**. Stop the running process before restarting to avoid conflicts on ports 8080/9091.

### Optional email

Email is not required for the application to start. For Gmail SMTP, set:

```text
SMTP_HOST=smtp.gmail.com
SMTP_PORT=587
SMTP_USER=<sender Gmail address>
SMTP_PASSWORD=<Google app password>
APP_ORDER_EMAIL=true
```

Use a Google app password, not your regular account password. Do not share or commit it. If retaining your local `application.properties`, preserve your database/email configuration. Increase SMTP timeouts in the configuration if the connection is slow.

Image uploads allow 5 MB per file and 8 MB per request. `server.tomcat.max-part-count=200` accommodates the product form's many attributes. Retain these settings when copying an older properties file.

## 5. Main workflows

- Catalog: search by name/SKU, filter, sort, paginate, open details and add to cart.
- Build PC: compatibility checks cover 10 core component groups; 9 additional groups only affect quantities and price. Excel quotation export, five browser-local configurations and grouped cart entries are supported.
- Checkout: authentication is required to place a COD order. Customers can review order history and cancel pending orders under the existing rules.
- Admin: product/category/attribute CRUD, account/role management, order processing, inventory imports, suppliers and sales statistics.
- Confirming an order deducts inventory; eligible cancellation restores deducted stock. Cart access is synchronized; inventory updates use transactions and JPA locks.
- TCP inventory lookup: `/admin/inventory-network` or the administration menu.

VNPAY is not integrated. Upgrading a prebuilt PC directly on its detail page and PDF quotation export are not completed features. Reports should describe the implemented COD/Excel scope accurately.

## 6. Separate TCP client

Start the website with a working MySQL connection. Copy an actual SKU from Admin → Products. TCP binds only to `127.0.0.1` and is intended for processes on the same machine. The website uses port 8080; TCP defaults to 9091.

Compile the plain Java classes without Spring dependencies:

```text
javac -encoding UTF-8 -d target/tcp-client src/main/java/com/example/website_maytinh/network/StockTcpServer.java src/main/java/com/example/website_maytinh/network/StockTcpClient.java
java -cp target/tcp-client com.example.website_maytinh.network.StockTcpClient THNS-1062950403 9091
```

Replace the sample SKU with one present in your database. If the server port changes, pass the same port to the client. Use separate terminals for multiple clients, or run `StockTcpClient.main()` in IntelliJ with Program arguments `SKU 9091`.

An `OK` reply contains SKU/name/stock/price; `NOT_FOUND` means the SKU was not found. The server has four workers, a bounded queue, timeouts and resource cleanup. See the [concurrency/network design guide](docs/HUONG_DAN_DONG_THOI_VA_LAP_TRINH_MANG.md), currently in Vietnamese.

## 7. Checks and packaging

### Spring tests and Maven build

```powershell
.\mvnw.cmd verify
```

```bash
bash mvnw verify
```

The test profile uses H2 and does not verify actual MySQL behavior. `verify` does not automatically run every standalone `main` program in `tests/`.

### All seven standalone suites

Windows PowerShell:

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File scripts/run-checks.ps1
```

macOS/Linux:

```bash
bash scripts/run-checks.sh
```

The runners check required tools, compile into `target/standalone-checks`, and run four Java suites (basic rules, advanced rules, accessories and TCP) plus three JavaScript suites (Catalog, Build PC state and carousel). The TCP test uses a simulated lookup function; it does not replace shared-stock race tests or a real database client/server integration test.

After a successful `verify`, the executable JAR is `target/Website_MayTinh-0.0.1-SNAPSHOT.jar`. Run `java -jar target/Website_MayTinh-0.0.1-SNAPSHOT.jar` with the same environment variables. Do not run the JAR and IDE application on the same ports simultaneously.

package com.example.website_maytinh;

import com.example.website_maytinh.entity.OrderStatus;
import com.example.website_maytinh.repository.OrderRepository;
import com.example.website_maytinh.service.DonHangService;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContextInitializer;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;
import java.util.*;
import java.util.concurrent.*;
import static org.junit.jupiter.api.Assertions.*;

/** Opt-in integration tests against an isolated, real MySQL database. */
@SpringBootTest
@ActiveProfiles("mysql-concurrency")
@EnabledIfEnvironmentVariable(named="RUN_MYSQL_CONCURRENCY_TESTS", matches="true")
@ContextConfiguration(initializers=MySqlStockConcurrencyTest.DatabaseGuard.class)
class MySqlStockConcurrencyTest {
    public static class DatabaseGuard implements ApplicationContextInitializer<ConfigurableApplicationContext> {
        @Override public void initialize(ConfigurableApplicationContext context) {
            String url = context.getEnvironment().getProperty("spring.datasource.url", "");
            String database = url.substring(url.lastIndexOf('/') + 1).split("\\?", 2)[0];
            if (!url.startsWith("jdbc:mysql://") || !database.equals("computer_store_concurrency_test")) {
                throw new IllegalStateException("Tests require the dedicated computer_store_concurrency_test schema.");
            }
        }
    }

    @Autowired JdbcTemplate jdbc;
    @Autowired PlatformTransactionManager transactions;
    @Autowired DonHangService service;
    @Autowired OrderRepository orders;
    private long product;
    private final List<Long> createdOrders = new ArrayList<>();

    @BeforeEach void setup() {
        assertEquals("computer_store_concurrency_test", jdbc.queryForObject("SELECT DATABASE()", String.class));
        assertEquals("InnoDB", jdbc.queryForObject(
            "SELECT ENGINE FROM information_schema.tables WHERE table_schema=DATABASE() AND table_name='products'", String.class));
        String sku = "RACE-" + UUID.randomUUID();
        jdbc.update("INSERT INTO products(sku,name,price,stock_quantity,product_type) VALUES(?,?,100,1,'COMPONENT')", sku, "Concurrency test product");
        product = jdbc.queryForObject("SELECT id FROM products WHERE sku=?", Long.class, sku);
    }

    private long createOrder(String status) {
        String marker = "RACE-" + UUID.randomUUID();
        jdbc.update("INSERT INTO orders(receiver_name,receiver_phone,province,district,address_detail,order_note,order_date,total_amount,payment_method,status) VALUES('Test','0900000000','Test','Test','Test',?,NOW(),100,'COD',?)", marker,status);
        long id=jdbc.queryForObject("SELECT id FROM orders WHERE order_note=?",Long.class,marker);
        createdOrders.add(id);
        jdbc.update("INSERT INTO order_details(order_id,product_id,quantity,unit_price) VALUES(?,?,1,100)",id,product);
        return id;
    }

    private List<Boolean> race(long first, long second, OrderStatus target) throws Exception {
        CyclicBarrier barrier = new CyclicBarrier(2);
        ExecutorService executor = Executors.newFixedThreadPool(2);
        try {
            List<Future<Boolean>> futures = new ArrayList<>();
            for (long id : new long[]{first, second}) {
                futures.add(executor.submit(() -> {
                    TransactionTemplate transaction = new TransactionTemplate(transactions);
                    transaction.setIsolationLevel(TransactionDefinition.ISOLATION_REPEATABLE_READ);
                    transaction.setTimeout(20);
                    try {
                        transaction.executeWithoutResult(status -> {
                            // Establish the stale snapshot/context before either update starts.
                            orders.findById(id).orElseThrow();
                            jdbc.queryForObject("SELECT stock_quantity FROM products WHERE id=?",Integer.class,product);
                            try { barrier.await(10,TimeUnit.SECONDS); }
                            catch (Exception error) { throw new RuntimeException(error); }
                            service.updateStatus(id,target);
                        });
                        return true;
                    } catch (IllegalStateException expected) {
                        if (expected.getMessage()!=null && expected.getMessage().startsWith("Không đủ tồn kho")) return false;
                        throw expected;
                    }
                }));
            }
            List<Boolean> results = new ArrayList<>();
            for (Future<Boolean> future : futures) results.add(future.get(30,TimeUnit.SECONDS));
            return results;
        } finally { executor.shutdownNow(); }
    }

    @Test void twoOrdersCompeteForLastUnit() throws Exception {
        long a=createOrder("PENDING"), b=createOrder("PENDING");
        List<Boolean> results=race(a,b,OrderStatus.CONFIRMED);
        assertEquals(1,results.stream().filter(Boolean::booleanValue).count());
        assertEquals(0,jdbc.queryForObject("SELECT stock_quantity FROM products WHERE id=?",Integer.class,product));
        assertEquals(1,jdbc.queryForObject("SELECT COUNT(*) FROM orders WHERE id IN (?,?) AND status='CONFIRMED'",Integer.class,a,b));
        assertEquals(1,jdbc.queryForObject("SELECT COUNT(*) FROM orders WHERE id IN (?,?) AND status='PENDING'",Integer.class,a,b));
    }

    @Test void confirmingSameOrderTwiceDeductsOnce() throws Exception {
        long id=createOrder("PENDING");
        assertEquals(List.of(true,true),race(id,id,OrderStatus.CONFIRMED));
        assertEquals(0,jdbc.queryForObject("SELECT stock_quantity FROM products WHERE id=?",Integer.class,product));
        assertEquals("CONFIRMED",jdbc.queryForObject("SELECT status FROM orders WHERE id=?",String.class,id));
    }

    @Test void cancellingSameOrderTwiceRestoresOnce() throws Exception {
        long id=createOrder("CONFIRMED");
        jdbc.update("UPDATE products SET stock_quantity=0 WHERE id=?",product);
        assertEquals(List.of(true,true),race(id,id,OrderStatus.CANCELLED));
        assertEquals(1,jdbc.queryForObject("SELECT stock_quantity FROM products WHERE id=?",Integer.class,product));
        assertEquals("CANCELLED",jdbc.queryForObject("SELECT status FROM orders WHERE id=?",String.class,id));
    }

    @AfterEach void cleanup() {
        for(long id:createdOrders) {
            jdbc.update("DELETE FROM order_details WHERE order_id=?",id);
            jdbc.update("DELETE FROM orders WHERE id=?",id);
        }
        if(product!=0) jdbc.update("DELETE FROM products WHERE id=?",product);
    }
}

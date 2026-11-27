package com.example.website_maytinh;

import com.example.website_maytinh.dto.BuildPcDto.Component;
import com.example.website_maytinh.entity.Order;
import com.example.website_maytinh.entity.OrderDetail;
import com.example.website_maytinh.entity.OrderStatus;
import com.example.website_maytinh.entity.Product;
import com.example.website_maytinh.entity.Supplier;
import com.example.website_maytinh.entity.User;
import com.example.website_maytinh.repository.OrderRepository;
import com.example.website_maytinh.repository.ProductRepository;
import com.example.website_maytinh.repository.SupplierRepository;
import com.example.website_maytinh.repository.UserRepository;
import com.example.website_maytinh.service.BuildPcService;
import com.example.website_maytinh.service.DonHangService;
import com.example.website_maytinh.service.EmailService;
import com.example.website_maytinh.service.KhoService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ActiveProfiles("test")
@SpringBootTest(properties = {"app.order-email=true", "app.mail-from=store@example.test"})
@Import(OrderWarehouseWorkflowTest.MailConfiguration.class)
class OrderWarehouseWorkflowTest {
    @Autowired ProductRepository products;
    @Autowired OrderRepository orders;
    @Autowired SupplierRepository suppliers;
    @Autowired UserRepository users;
    @Autowired KhoService warehouse;
    @Autowired DonHangService orderService;
    @Autowired EmailService email;
    @Autowired WebApplicationContext web;
    @Autowired CapturingMailSender sender;

    @TestConfiguration
    static class MailConfiguration {
        @Bean @Primary
        CapturingMailSender workflowMailSender() {
            return new CapturingMailSender();
        }
    }

    static class CapturingMailSender extends JavaMailSenderImpl {
        final List<SimpleMailMessage> messages = new ArrayList<>();

        @Override
        public void send(SimpleMailMessage message) {
            messages.add(new SimpleMailMessage(message));
        }
    }

    @Test
    void approvingLastUnitCancelsOtherOrderAndShipsWinner() throws Exception {
        Product product = product("LAST-UNIT", 1);
        Order winner = place(product, "winner@example.test");
        Order other = place(product, "other@example.test");
        email.sendOrderSuccessEmail(winner);
        assertTrue(sender.messages.stream().anyMatch(message ->
                "store@example.test".equals(message.getFrom())
                        && message.getSubject().contains("tiếp nhận")));

        var update = orderService.updateStatus(winner.getId(), OrderStatus.CONFIRMED);
        assertEquals(1, update.cancelledOrders());
        assertEquals(0, products.findById(product.getId()).orElseThrow().getStockQuantity());
        Order cancelled = orders.findById(other.getId()).orElseThrow();
        assertEquals(OrderStatus.CANCELLED, cancelled.getStatus());
        assertTrue(cancelled.getCancellationReason().contains("được duyệt trước"));
        assertTrue(sender.messages.stream().anyMatch(message ->
                "other@example.test".equals(message.getTo()[0])
                        && message.getText().contains("được duyệt trước")));

        assertThrows(IllegalArgumentException.class,
                () -> orderService.updateStatus(winner.getId(), OrderStatus.SHIPPING));
        assertThrows(IllegalArgumentException.class,
                () -> orderService.updateStatus(winner.getId(), OrderStatus.SHIPPING, -1L));
        adminPage("/admin/donhang/" + winner.getId());
        adminPage("/admin/giaohang");
        var mvc = MockMvcBuilders.webAppContextSetup(web).apply(springSecurity()).build();
        String deliveryUrl = "/admin/giaohang/" + winner.getId();
        mvc.perform(post(deliveryUrl).with(user("admin").roles("ADMIN")).with(csrf())
                        .param("status", "SHIPPING").param("carrierId", "1").param("tracking", "MANUAL"))
                .andExpect(redirectedUrl("/admin/giaohang"));
        assertEquals(OrderStatus.SHIPPING, orders.findById(winner.getId()).orElseThrow().getStatus());
        adminPage("/admin/giaohang");
        mvc.perform(post(deliveryUrl).with(user("admin").roles("ADMIN")).with(csrf()).param("status", "COMPLETED"))
                .andExpect(redirectedUrl("/admin/giaohang"));
        Order delivered = orders.findById(winner.getId()).orElseThrow();
        assertEquals(OrderStatus.COMPLETED, delivered.getStatus());
        assertEquals("PCEXP-" + winner.getId(), delivered.getTrackingNumber());
        assertEquals("PC Store Nhanh", delivered.getShippingCarrier());
        assertNotNull(delivered.getShippedAt());
        assertNotNull(delivered.getDeliveredAt());
        adminPage("/admin/donhang/" + winner.getId());
    }

    @Test
    void approvedReceiptAddsStockOnlyOnce() throws Exception {
        Product product = product("INCOMING", 1);
        User clerk = new User();
        clerk.setUsername("stock-clerk");
        clerk.setEmail("clerk@example.test");
        clerk.setFullName("Stock clerk");
        clerk.setPassword("unused");
        clerk = users.save(clerk);
        Supplier supplier = new Supplier();
        supplier.setName("Supplier");
        supplier.setPhone("0123456789");
        supplier = suppliers.save(supplier);
        var receipt = warehouse.createImport(clerk, supplier.getId(), null, List.of(product.getId()),
                List.of(3), List.of(BigDecimal.TEN));
        assertNull(receipt.getReceivedAt());
        assertEquals(1, products.findById(product.getId()).orElseThrow().getStockQuantity());
        adminPage("/admin/nhaphang");
        adminPage("/admin/nhaphang/" + receipt.getId());
        assertTrue(warehouse.receiveImport(receipt.getId()));
        assertFalse(warehouse.receiveImport(receipt.getId()));
        assertEquals(4, products.findById(product.getId()).orElseThrow().getStockQuantity());
        adminPage("/admin/nhaphang/" + receipt.getId());
        adminPage("/admin/inventory-network");
    }

    @Test
    void budgetSearchSkipsIncompatibleOrUnavailableParts() {
        var catalog = List.of(
                component(1, 7, 4_000_000, 1, Map.of("Socket", "AM5", "Đồ họa tích hợp", "Có", "Kèm tản nhiệt", "Có")),
                component(2, 8, 2_000_000, 1, Map.of("Socket", "AM4")),
                component(3, 8, 4_000_000, 1, Map.of("Socket", "AM5", "Chuẩn RAM", "DDR5")),
                component(4, 10, 1_000_000, 0, Map.of("Chuẩn RAM", "DDR5")),
                component(5, 10, 2_000_000, 1, Map.of("Chuẩn RAM", "DDR5")),
                component(9, 10, 3_000_000, 1, Map.of("Chuẩn RAM", "DDR5")),
                component(6, 11, 2_000_000, 1, Map.of()),
                component(7, 13, 2_000_000, 1, Map.of()),
                component(8, 14, 2_000_000, 1, Map.of()));
        var builder = new BuildPcService(null, null) {
            @Override public List<Component> catalog() { return catalog; }
        };
        var budget = BigDecimal.valueOf(20_000_000);
        var quote = builder.recommend(budget, List.of());
        assertFalse(quote.hasErrors());
        assertEquals(6, quote.lines().size());
        var selected = quote.lines().stream().map(line -> line.product().id()).toList();
        var alternative = builder.recommend(budget, selected);
        assertNotEquals(selected, alternative.lines().stream().map(line -> line.product().id()).toList());
        assertEquals(java.util.Set.of(BigDecimal.valueOf(16_000_000), BigDecimal.valueOf(17_000_000)),
                java.util.Set.of(quote.total(), alternative.total()));
        assertThrows(IllegalArgumentException.class,
                () -> builder.recommend(BigDecimal.valueOf(15_000_000), List.of()));
        assertThrows(IllegalArgumentException.class,
                () -> builder.recommend(BigDecimal.valueOf(23_000_000), List.of()));
        var maxOnly = builder.recommend(BigDecimal.valueOf(16_000_000), List.of());
        assertEquals(BigDecimal.valueOf(16_000_000), maxOnly.total());
        assertThrows(IllegalArgumentException.class, () -> builder.recommend(BigDecimal.valueOf(16_000_000),
                maxOnly.lines().stream().map(line -> line.product().id()).toList()));
        var minOnly = builder.recommend(BigDecimal.valueOf(22_000_000), List.of());
        assertEquals(BigDecimal.valueOf(17_000_000), minOnly.total());
    }

    private void adminPage(String path) throws Exception {
        MockMvcBuilders.webAppContextSetup(web).apply(springSecurity()).build()
                .perform(get(path).with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk());
    }

    private Product product(String sku, int stock) {
        Product product = new Product();
        product.setSku(sku);
        product.setName(sku);
        product.setPrice(BigDecimal.TEN);
        product.setStockQuantity(stock);
        return products.save(product);
    }

    private Order place(Product product, String recipient) {
        Order order = new Order();
        order.setReceiverName("Customer");
        order.setReceiverPhone("0123456789");
        order.setReceiverEmail(recipient);
        order.setProvince("Province");
        order.setDistrict("District");
        order.setAddressDetail("Address");
        order.setTotalAmount(BigDecimal.TEN);
        order.setPaymentMethod("COD");
        OrderDetail detail = new OrderDetail();
        detail.setOrder(order);
        detail.setProduct(product);
        detail.setQuantity(1);
        detail.setUnitPrice(BigDecimal.TEN);
        order.setOrderDetails(List.of(detail));
        return orders.save(order);
    }

    private Component component(long id, int group, int price, int stock, Map<String, String> specs) {
        return new Component(id, group, "Part " + id, "SKU-" + id, BigDecimal.valueOf(price), stock, null, specs);
    }
}

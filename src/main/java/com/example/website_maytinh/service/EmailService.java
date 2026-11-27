package com.example.website_maytinh.service;

import com.example.website_maytinh.entity.Order;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.MailParseException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

@Service
@RequiredArgsConstructor
public class EmailService {
    private static final System.Logger LOG = System.getLogger(EmailService.class.getName());
    private final JavaMailSender mailSender;

    @Value("${spring.mail.username:}")
    private String username;
    @Value("${app.mail-from:}")
    private String from;
    @Value("${app.order-email:}")
    private String enabled;

    public boolean isOrderEmailEnabled() {
        return enabled.isBlank() ? !senderAddress().isBlank() : Boolean.parseBoolean(enabled);
    }

    private String senderAddress() {
        return from.isBlank() ? username : from;
    }

    public void sendOrderSuccessEmail(Order order) {
        send(order.getReceiverEmail(), "Đã tiếp nhận đơn #" + order.getId(),
                "Cảm ơn bạn đã đặt hàng tại PC Store. Đơn #" + order.getId()
                        + " đang chờ xử lý.\nNgười nhận: " + order.getReceiverName()
                        + "\nĐịa chỉ giao hàng: " + order.getAddressDetail() + ", "
                        + order.getDistrict() + ", " + order.getProvince()
                        + "\nTổng thanh toán khi nhận hàng: "
                        + java.text.NumberFormat.getNumberInstance(java.util.Locale.forLanguageTag("vi-VN"))
                                .format(order.getTotalAmount()) + " ₫.");
    }

    public void notifyCancellationAfterCommit(String recipient, Long orderId, String reason) {
        if (!isOrderEmailEnabled() || recipient == null || recipient.isBlank()) return;
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                try {
                    send(recipient, "Đơn #" + orderId + " đã hủy", "Lý do hủy đơn #" + orderId + ": " + reason);
                } catch (MailException failure) {
                    LOG.log(System.Logger.Level.WARNING, "Không gửi được email hủy đơn #" + orderId, failure);
                }
            }
        });
    }

    private void send(String recipient, String subject, String body) {
        if (senderAddress().isBlank()) throw new MailParseException("Chưa đặt địa chỉ người gửi SMTP.");
        var message = new SimpleMailMessage();
        message.setFrom(senderAddress());
        message.setTo(recipient);
        message.setSubject("[PC Store] " + subject);
        message.setText(body);
        mailSender.send(message);
    }
}

package com.example.website_maytinh.service;

import com.example.website_maytinh.entity.Order;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

@Service
public class EmailService {

    @Autowired
    private JavaMailSender mailSender;

    public void sendOrderSuccessEmail(String toEmail, Order order) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");

            helper.setTo(toEmail);
            helper.setSubject("[Store PC] Xác nhận đơn hàng thành công #" + order.getId());

            // Nội dung email dạng HTML
            StringBuilder htmlContent = new StringBuilder();
            htmlContent.append("<div style='font-family: Arial, sans-serif; color: #333;'>");
            htmlContent.append("<h2 style='color: #02a4ef;'>Cảm ơn bạn đã đặt hàng tại Store PC!</h2>");
            htmlContent.append("<p>Đơn hàng của bạn đã được tiếp nhận và đang chờ xử lý.</p>");
            htmlContent.append("<h3>Thông tin đơn hàng #").append(order.getId()).append("</h3>");
            htmlContent.append("<ul>");
            htmlContent.append("<li><b>Người nhận:</b> ").append(org.springframework.web.util.HtmlUtils.htmlEscape(order.getReceiverName())).append("</li>");
            htmlContent.append("<li><b>Số điện thoại:</b> ").append(org.springframework.web.util.HtmlUtils.htmlEscape(order.getReceiverPhone())).append("</li>");
            htmlContent.append("<li><b>Địa chỉ giao hàng:</b> ").append(org.springframework.web.util.HtmlUtils.htmlEscape(order.getAddressDetail())).append(", ").append(org.springframework.web.util.HtmlUtils.htmlEscape(order.getDistrict())).append(", ").append(org.springframework.web.util.HtmlUtils.htmlEscape(order.getProvince())).append("</li>");
            htmlContent.append("<li><b>Phương thức thanh toán:</b> ").append(org.springframework.web.util.HtmlUtils.htmlEscape(order.getPaymentMethod())).append("</li>");
            htmlContent.append("<li><b>Tổng thanh toán:</b> <span style='color: #EF4D02; font-weight: bold;'>")
                    .append(String.format("%,.0f", order.getTotalAmount())).append(" ₫</span></li>");
            htmlContent.append("</ul>");
            htmlContent.append("<p>Chúng tôi sẽ liên hệ sớm nhất để giao hàng. Mọi thắc mắc xin vui lòng liên hệ Hotline: 1900 6868.</p>");
            htmlContent.append("<br><p>Trân trọng,<br><b>Đội ngũ nhóm Java Hệ thống quản lý PC</b></p>");
            htmlContent.append("</div>");

            helper.setText(htmlContent.toString(), true); // true để bật HTML

            mailSender.send(message);
        } catch (MessagingException e) {
            e.printStackTrace();
        }
    }
}
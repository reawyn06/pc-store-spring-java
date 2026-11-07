package com.example.website_maytinh.controller;

import com.example.website_maytinh.exception.KhongTimThayException;
import com.example.website_maytinh.exception.NghiepVuException;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.servlet.ModelAndView;
import java.util.Map;
import java.util.UUID;

/** Safe HTML and JSON errors. Existing controller-local handlers retain priority. */
@ControllerAdvice
public class ApplicationExceptionHandler {
    private static final Logger log = LoggerFactory.getLogger(ApplicationExceptionHandler.class);

    @ExceptionHandler(Exception.class)
    public Object handle(Exception error, HttpServletRequest request) {
        int status = 500;
        if (error instanceof ErrorResponse response) status = response.getStatusCode().value();
        else if (error instanceof KhongTimThayException) status = 404;
        else if (error instanceof NghiepVuException || error instanceof IllegalArgumentException) status = 400;
        else if (error instanceof DataIntegrityViolationException) status = 409;
        else if (error instanceof DataAccessException) status = 503;
        String reference = UUID.randomUUID().toString();
        if (status >= 500) log.error("Request failed, reference={}", reference, error);
        else log.warn("Request rejected, reference={}, status={}, type={}", reference, status, error.getClass().getSimpleName());
        String message = switch (status) {
            case 400 -> "Dữ liệu gửi lên chưa hợp lệ. Hãy kiểm tra các trường và thử lại.";
            case 403 -> "Bạn không có quyền thực hiện thao tác này. Hãy đăng nhập lại nếu phiên đã hết hạn.";
            case 404 -> "Trang hoặc dữ liệu bạn cần tìm không còn tồn tại.";
            case 405 -> "Thao tác này không được hỗ trợ tại địa chỉ hiện tại.";
            case 409 -> "Dữ liệu bị trùng hoặc đang được sử dụng. Hãy tải lại trang và kiểm tra trước khi lưu.";
            case 413 -> "Tệp tải lên vượt quá dung lượng cho phép. Hãy chọn ảnh nhỏ hơn 5 MB.";
            case 503 -> "Chưa thể kết nối dữ liệu. Vui lòng thử lại sau.";
            default -> status < 500 ? "Không thể thực hiện yêu cầu này. Hãy kiểm tra và thử lại." : "Hệ thống đang gặp sự cố. Vui lòng thử lại sau.";
        };
        if (request.getRequestURI().startsWith(request.getContextPath() + "/api/")
                || (request.getHeader("Accept") != null && request.getHeader("Accept").contains("application/json"))) {
            return ResponseEntity.status(status).body(Map.of("status", status, "message", message, "reference", reference));
        }
        ModelAndView view = new ModelAndView("error/common");
        view.setStatus(HttpStatus.valueOf(status));
        view.addObject("status", status);
        view.addObject("safeMessage", message);
        view.addObject("reference", reference);
        return view;
    }
}

package com.example.website_maytinh.exception;

// trùng tài khoản, sai mật khẩu...
public class NghiepVuException extends RuntimeException {

    public NghiepVuException(String message) {
        super(message);
    }
}

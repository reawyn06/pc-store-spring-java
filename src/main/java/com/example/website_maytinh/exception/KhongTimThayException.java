package com.example.website_maytinh.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

@ResponseStatus(HttpStatus.NOT_FOUND)
public class KhongTimThayException extends RuntimeException {

    public KhongTimThayException(String message) {
        super(message);
    }
}

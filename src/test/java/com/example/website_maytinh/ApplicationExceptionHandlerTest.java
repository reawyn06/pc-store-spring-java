package com.example.website_maytinh;

import com.example.website_maytinh.controller.ApplicationExceptionHandler;
import com.example.website_maytinh.exception.KhongTimThayException;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import org.springframework.web.servlet.ModelAndView;
import static org.junit.jupiter.api.Assertions.*;

class ApplicationExceptionHandlerTest {
    private final ApplicationExceptionHandler handler = new ApplicationExceptionHandler();
    @Test void missingRecordKeeps404() {
        var result = (ModelAndView) handler.handle(new KhongTimThayException("private"), new MockHttpServletRequest());
        assertEquals(404, result.getStatus().value());
        assertFalse(result.getModel().toString().contains("private"));
    }
    @Test void frameworkStatusIsNotTurnedInto500() {
        var result = (ModelAndView) handler.handle(new ResponseStatusException(HttpStatus.METHOD_NOT_ALLOWED), new MockHttpServletRequest());
        assertEquals(405, result.getStatus().value());
    }
    @Test void apiReceivesJsonAndNeverLeaksSql() {
        var request = new MockHttpServletRequest("POST", "/api/build-pc/quote");
        var result = (ResponseEntity<?>) handler.handle(new DataIntegrityViolationException("SELECT secret_password"), request);
        assertEquals(409, result.getStatusCode().value());
        assertFalse(result.getBody().toString().contains("secret_password"));
        assertTrue(result.getBody().toString().contains("reference"));
    }
    @Test void unexpectedFailureHasSupportReference() {
        var result = (ModelAndView) handler.handle(new RuntimeException("private-token"), new MockHttpServletRequest());
        assertEquals(500, result.getStatus().value());
        assertNotNull(result.getModel().get("reference"));
        assertFalse(result.getModel().toString().contains("private-token"));
    }
}

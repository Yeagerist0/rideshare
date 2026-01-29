package org.example.rideshare.exception;

import org.junit.jupiter.api.Test;
import org.springframework.core.MethodParameter;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class GlobalExceptionHandlerTest {
    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    void handlesValidationWithAndWithoutFieldErrors() throws NoSuchMethodException {
        MethodParameter param = new MethodParameter(Object.class.getMethod("toString"), -1);
        BeanPropertyBindingResult emptyBinding = new BeanPropertyBindingResult(new Object(), "req");

        ResponseEntity<Map<String, Object>> fallback = handler.handleValidation(
                new MethodArgumentNotValidException(param, emptyBinding));
        assertEquals(HttpStatus.BAD_REQUEST, fallback.getStatusCode());
        assertEquals("Validation failed", fallback.getBody().get("message"));

        BeanPropertyBindingResult fieldBinding = new BeanPropertyBindingResult(new Object(), "req");
        fieldBinding.addError(new FieldError("req", "pickupLocation", "Pickup is required"));
        ResponseEntity<Map<String, Object>> withField = handler.handleValidation(
                new MethodArgumentNotValidException(param, fieldBinding));
        assertEquals("Pickup is required", withField.getBody().get("message"));
    }

    @Test
    void mapsNotFoundBadRequestAndRedactsGenericErrors() {
        ResponseEntity<Map<String, Object>> nf = handler.handleNotFound(new NotFoundException("Ride missing"));
        assertEquals(HttpStatus.NOT_FOUND, nf.getStatusCode());
        assertEquals("Ride missing", nf.getBody().get("message"));

        ResponseEntity<Map<String, Object>> br = handler.handleBadRequest(new BadRequestException("Bad input"));
        assertEquals(HttpStatus.BAD_REQUEST, br.getStatusCode());
        assertEquals("Bad input", br.getBody().get("message"));

        ResponseEntity<Map<String, Object>> internal = handler.handleGeneric(
                new RuntimeException("secret-db-connection-string"));
        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, internal.getStatusCode());
        assertFalse(String.valueOf(internal.getBody().get("message")).contains("secret-db"));
    }
}

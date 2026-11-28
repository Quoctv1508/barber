package com.example.barber.exception;

import java.time.LocalDateTime;

public class ResourceNotFoundException extends RuntimeException {

    public ResourceNotFoundException(String message) {
        super(message);
    }

}

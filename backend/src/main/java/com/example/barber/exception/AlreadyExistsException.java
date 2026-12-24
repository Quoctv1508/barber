package com.example.barber.exception;

import lombok.Getter;

@Getter 
public class AlreadyExistsException extends RuntimeException{

    private final String field; // field bị trùng, vd "phone", "email"

    public AlreadyExistsException(String field, String message) {
        super(message);
        this.field = field;
    }
}

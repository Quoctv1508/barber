package com.example.barber.exception;

public class PhoneAlreadyExistsException extends RuntimeException{

    public PhoneAlreadyExistsException(String message) {
        super(message);
    }
    
}

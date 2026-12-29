package com.example.barber.exception;

import lombok.Getter;

// Dữ liệu đúng định dạng nhưng sai nghiệp vụ ở 1 ô (vd categoryId không tồn tại) -> 400 kèm fieldErrors
@Getter
public class InvalidFieldException extends RuntimeException {

    private final String field;

    public InvalidFieldException(String field, String message) {
        super(message);
        this.field = field;
    }
}

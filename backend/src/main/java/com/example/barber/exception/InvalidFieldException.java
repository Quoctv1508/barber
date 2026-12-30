package com.example.barber.exception;

import java.util.LinkedHashMap;
import java.util.Map;

import lombok.Getter;

// Dữ liệu đúng định dạng nhưng sai nghiệp vụ (vd categoryId không tồn tại, ca làm chồng nhau)
// -> 400 kèm fieldErrors. Một ô hoặc nhiều ô cùng lúc (form có nhiều dòng như lịch làm tuần).
@Getter
public class InvalidFieldException extends RuntimeException {

    private final Map<String, String> fieldErrors;

    public InvalidFieldException(String field, String message) {
        this(Map.of(field, message));
    }

    public InvalidFieldException(Map<String, String> fieldErrors) {
        super(fieldErrors.values().stream().findFirst().orElse("Dữ liệu không hợp lệ"));
        this.fieldErrors = Map.copyOf(new LinkedHashMap<>(fieldErrors));
    }
}

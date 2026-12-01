package com.example.barber.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record UserCreateRequest(
     @NotBlank(message = "Họ tên không được để trống")
    @Size(max = 100)
    String fullName,

    @NotBlank 
    @Pattern (regexp = "^0\\d{9}$", message = "Số điện thoại phải gồm 10 số, bắt đầu bằng 0")
    String phone,

        
    @Email(regexp = "^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$", message = "Email không hợp lệ") 
    @Size(max = 255, message = "Email tối đa 255 ký tự")
    String email,

    @NotBlank(message = "Mật khẩu không được để trống") 
    @Size(min = 6, max = 72, message = "Mật khẩu phải từ 8 đến 72 ký tự") 
    String password
) {

}

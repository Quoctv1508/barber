package com.example.barber.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;


public record RegisterRequest(
    @NotBlank(message = "Họ tên không được để trống")
    @Size(max = 100)
    String fullName,

    @NotBlank 
    @Pattern(regexp = "^0\\d{9}$", message = "Số điện thoại phải gồm 10 số, bắt đầu bằng 0")
    String phone,

        
    @NotBlank(message = "Email không được để trống") 
    @Email(regexp = "^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$", message = "Email không hợp lệ") 
    @Size(max = 255, message = "Email tối đa 255 ký tự")
    String email,

    @NotBlank(message = "Password không được để trống") 
    @Size(min = 6, message = "Mật khẩu phải có ít nhất 6 ký tự") 
    String password
    



) {
}

package org.example.rideshare.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class LoginRequest {
    @NotBlank(message = "Username is required")
    @Size(max = 64)
    private String username;

    @NotBlank(message = "Password is required")
    @Size(max = 128)
    private String password;
}

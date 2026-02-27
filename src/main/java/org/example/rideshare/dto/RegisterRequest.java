package org.example.rideshare.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class RegisterRequest {
    @NotBlank(message = "Username is required")
    @Size(min = 3, max = 64)
    private String username;

    @NotBlank(message = "Password is required")
    @Size(min = 6, max = 128)
    private String password;

    @NotBlank(message = "Role is required")
    private String role;
}

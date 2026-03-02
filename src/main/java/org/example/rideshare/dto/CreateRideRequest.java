package org.example.rideshare.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class CreateRideRequest {
    @NotBlank(message = "Pickup is required")
    @Size(max = 200, message = "Pickup location too long")
    private String pickupLocation;

    @NotBlank(message = "Drop is required")
    @Size(max = 200, message = "Drop location too long")
    private String dropLocation;
    private Double distanceKm;
}

package org.example.rideshare.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DriverSummaryResponse {
    private String driverId;
    private long completedRides;
    private double totalEarnings;
    private double averageRating;
}

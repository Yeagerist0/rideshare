package org.example.rideshare.model;

import lombok.*;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import java.util.Date;

@Document(collection = "rides")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Ride {
    @Id
    private String id;
    private String userId;
    private String driverId;
    private String pickupLocation;
    private String dropLocation;
    private String status; // REQUESTED, ACCEPTED, COMPLETED
    private Double distanceKm;
    private Double fareAmount;
    private Integer rating;
    private String feedback;
    private Double cancellationFee;
    private Date acceptedAt;
    private Date completedAt;
    private Date cancelledAt;
    private Date createdAt;
}

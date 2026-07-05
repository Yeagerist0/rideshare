package org.example.rideshare.service;

import org.example.rideshare.dto.CreateRideRequest;
import org.example.rideshare.exception.BadRequestException;
import org.example.rideshare.exception.NotFoundException;
import org.example.rideshare.model.Ride;
import org.example.rideshare.model.User;
import org.example.rideshare.repository.RideRepository;
import org.example.rideshare.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.Date;
import java.util.List;

@Service
public class RideService {
    @Autowired
    private RideRepository rideRepository;
    @Autowired
    private UserRepository userRepository;
    private final FareEstimatorService fareEstimator = new FareEstimatorService();

    private User getUserByUsername(String username) {
        return userRepository.findByUsername(username)
                .orElseThrow(() -> new NotFoundException("User not found"));
    }

    public Ride createRide(CreateRideRequest request, String username) {
        User user = getUserByUsername(username);
        if (!"ROLE_USER".equals(user.getRole())) {
            throw new BadRequestException("Only users can request rides");
        }
        String pickup = request.getPickupLocation() == null ? "" : request.getPickupLocation().trim();
        String drop = request.getDropLocation() == null ? "" : request.getDropLocation().trim();
        if (pickup.isEmpty() || drop.isEmpty()) {
            throw new BadRequestException("Pickup and drop locations are required");
        }
        if (pickup.equalsIgnoreCase(drop)) {
            throw new BadRequestException("Pickup and drop locations must differ");
        }
        Double dist = request.getDistanceKm();
        Double fare = dist != null ? fareEstimator.estimateFare(dist) : null;
        Ride ride = Ride.builder()
                .userId(user.getId())
                .driverId(null)
                .pickupLocation(pickup)
                .dropLocation(drop)
                .distanceKm(dist)
                .fareAmount(fare)
                .status("REQUESTED")
                .createdAt(new Date())
                .build();
        return rideRepository.save(ride);
    }

    private Ride findRideOrThrow(String rideId) {
        if (rideId == null || rideId.isBlank()) {
            throw new BadRequestException("rideId must not be blank");
        }
        return rideRepository.findById(rideId.trim())
                .orElseThrow(() -> new NotFoundException("Ride not found"));
    }

    public Ride getRideById(String rideId, String username) {
        User caller = getUserByUsername(username);
        Ride ride = rideRepository.findById(rideId)
                .orElseThrow(() -> new NotFoundException("Ride not found"));
        boolean isParticipant = caller.getId().equals(ride.getUserId())
                || (ride.getDriverId() != null && caller.getId().equals(ride.getDriverId()));
        if (!isParticipant) {
            throw new BadRequestException("Not authorized to view this ride");
        }
        return ride;
    }

    public List<Ride> getUserRides(String username) {
        return getUserRides(username, null);
    }

    public List<Ride> getUserRides(String username, String status) {
        User user = getUserByUsername(username);
        if (status == null || status.isBlank()) {
            return rideRepository.findByUserId(user.getId());
        }
        String norm = status.trim().toUpperCase();
        if (!List.of("REQUESTED", "ACCEPTED", "COMPLETED", "CANCELLED").contains(norm)) {
            throw new BadRequestException("Invalid ride status filter: " + status);
        }
        return rideRepository.findByUserIdAndStatus(user.getId(), norm);
    }

    public List<Ride> getDriverRides(String username) {
        User driver = getUserByUsername(username);
        if (!"ROLE_DRIVER".equals(driver.getRole())) {
            throw new BadRequestException("Only drivers can query assigned rides");
        }
        return rideRepository.findByDriverId(driver.getId());
    }

    public org.example.rideshare.dto.DriverSummaryResponse getDriverSummary(String username) {
        User driver = getUserByUsername(username);
        if (!"ROLE_DRIVER".equals(driver.getRole())) {
            throw new BadRequestException("Only drivers have earnings summaries");
        }
        List<Ride> completed = rideRepository.findByDriverIdAndStatus(driver.getId(), "COMPLETED");
        double total = 0.0;
        int ratedCount = 0;
        double ratingSum = 0.0;
        for (Ride r : completed) {
            if (r.getFareAmount() != null) total += r.getFareAmount();
            if (r.getRating() != null) {
                ratedCount++;
                ratingSum += r.getRating();
            }
        }
        double avg = ratedCount == 0 ? 0.0 : Math.round((ratingSum / ratedCount) * 100.0) / 100.0;
        return org.example.rideshare.dto.DriverSummaryResponse.builder()
                .driverId(driver.getId())
                .completedRides(completed.size())
                .totalEarnings(Math.round(total * 100.0) / 100.0)
                .averageRating(avg)
                .build();
    }

    public List<Ride> getPendingRides() {
        return rideRepository.findByStatus("REQUESTED");
    }

    public Ride acceptRide(String rideId, String username) {
        User driver = getUserByUsername(username);
        if (!"ROLE_DRIVER".equals(driver.getRole())) {
            throw new BadRequestException("Only drivers can accept rides");
        }
        Ride ride = rideRepository.findById(rideId)
                .orElseThrow(() -> new NotFoundException("Ride not found"));
        if (!"REQUESTED".equals(ride.getStatus())) {
            throw new BadRequestException("Ride is not in REQUESTED status");
        }
        if (driver.getId().equals(ride.getUserId())) {
            throw new BadRequestException("Driver cannot accept their own ride");
        }
        if (!rideRepository.findByDriverIdAndStatus(driver.getId(), "ACCEPTED").isEmpty()) {
            throw new BadRequestException("Driver already has an active accepted ride");
        }
        ride.setDriverId(driver.getId());
        ride.setStatus("ACCEPTED");
        return rideRepository.save(ride);
    }

    public Ride completeRide(String rideId, String username) {
        User caller = getUserByUsername(username);
        if (!"ROLE_USER".equals(caller.getRole())) {
            throw new BadRequestException("Only riders can submit ratings");
        }
        Ride ride = rideRepository.findById(rideId)
                .orElseThrow(() -> new NotFoundException("Ride not found"));
        boolean isRider = caller.getId().equals(ride.getUserId());
        boolean isDriver = caller.getId().equals(ride.getDriverId());
        if (!isRider && !isDriver) {
            throw new BadRequestException("Only ride participants can complete this ride");
        }
        if (!"ACCEPTED".equals(ride.getStatus())) {
            throw new BadRequestException("Ride is not in ACCEPTED status");
        }
        ride.setStatus("COMPLETED");
        return rideRepository.save(ride);
    }

    public Ride rateRide(String rideId, String username, Integer rating, String feedback) {
        User caller = getUserByUsername(username);
        Ride ride = rideRepository.findById(rideId)
                .orElseThrow(() -> new NotFoundException("Ride not found"));
        if (!caller.getId().equals(ride.getUserId())) {
            throw new BadRequestException("Only the rider can rate this ride");
        }
        if (!"COMPLETED".equals(ride.getStatus())) {
            throw new BadRequestException("Only COMPLETED rides can be rated");
        }
        if (ride.getRating() != null) {
            throw new BadRequestException("Ride has already been rated");
        }
        if (rating == null || rating < 1 || rating > 5) {
            throw new BadRequestException("Rating must be between 1 and 5");
        }
        ride.setRating(rating);
        String trimmed = feedback == null ? null : feedback.trim();
        ride.setFeedback(trimmed != null && !trimmed.isEmpty() ? trimmed : null);
        return rideRepository.save(ride);
    }

    public Ride cancelRide(String rideId, String username) {
        User caller = getUserByUsername(username);
        Ride ride = rideRepository.findById(rideId)
                .orElseThrow(() -> new NotFoundException("Ride not found"));
        if (!caller.getId().equals(ride.getUserId())) {
            throw new BadRequestException("Only the requesting rider can cancel this ride");
        }
        if (!"REQUESTED".equals(ride.getStatus())) {
            throw new BadRequestException("Only REQUESTED rides can be cancelled");
        }
        ride.setStatus("CANCELLED");
        return rideRepository.save(ride);
    }
}

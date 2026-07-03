package org.example.rideshare.controller;

import jakarta.validation.Valid;
import org.example.rideshare.dto.CreateRideRequest;
import org.example.rideshare.dto.RateRideRequest;
import org.example.rideshare.exception.BadRequestException;
import org.example.rideshare.model.Ride;
import org.example.rideshare.service.RideService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1")
public class RideController {
    @Autowired
    private RideService rideService;

    public RideController() {}

    public RideController(RideService rideService) {
        this.rideService = rideService;
    }

    private String getUsername() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || auth.getName() == null || auth.getName().isBlank()) {
            throw new BadRequestException("Authenticated user required");
        }
        return auth.getName();
    }

    @GetMapping("/rides/estimate")
    public ResponseEntity<java.util.Map<String, Object>> estimateFare(
            @RequestParam double distanceKm,
            @RequestParam(defaultValue = "1.0") double surge) {
        double fare = new org.example.rideshare.service.FareEstimatorService().estimateFare(distanceKm, surge);
        return ResponseEntity.ok(java.util.Map.of("distanceKm", distanceKm, "surge", surge, "estimatedFare", fare));
    }

    @PostMapping("/rides")
    public ResponseEntity<Ride> createRide(@Valid @RequestBody CreateRideRequest request) {
        Ride ride = rideService.createRide(request, getUsername());
        return ResponseEntity.status(201).body(ride);
    }

    @GetMapping("/rides/{rideId}")
    public ResponseEntity<Ride> getRideById(@PathVariable String rideId) {
        return ResponseEntity.ok(rideService.getRideById(rideId, getUsername()));
    }

    @GetMapping("/user/rides")
    public ResponseEntity<List<Ride>> getUserRides(@RequestParam(required = false) String status) {
        List<Ride> rides = rideService.getUserRides(getUsername(), status);
        return ResponseEntity.ok(rides);
    }

    @GetMapping("/driver/rides")
    public ResponseEntity<List<Ride>> getDriverRides() {
        return ResponseEntity.ok(rideService.getDriverRides(getUsername()));
    }

    @GetMapping("/driver/earnings")
    public ResponseEntity<org.example.rideshare.dto.DriverSummaryResponse> getDriverEarnings() {
        return ResponseEntity.ok(rideService.getDriverSummary(getUsername()));
    }

    @GetMapping("/driver/rides/requests")
    public ResponseEntity<List<Ride>> getPendingRides() {
        List<Ride> rides = rideService.getPendingRides();
        return ResponseEntity.ok(rides);
    }

    @PostMapping("/driver/rides/{rideId}/accept")
    public ResponseEntity<Ride> acceptRide(@PathVariable String rideId) {
        Ride ride = rideService.acceptRide(rideId, getUsername());
        return ResponseEntity.ok(ride);
    }

    @PostMapping("/rides/{rideId}/complete")
    public ResponseEntity<Ride> completeRide(@PathVariable String rideId) {
        Ride ride = rideService.completeRide(rideId, getUsername());
        return ResponseEntity.ok(ride);
    }

    @PostMapping("/rides/{rideId}/rate")
    public ResponseEntity<Ride> rateRide(@PathVariable String rideId, @Valid @RequestBody RateRideRequest request) {
        Ride ride = rideService.rateRide(rideId, getUsername(), request.getRating(), request.getFeedback());
        return ResponseEntity.ok(ride);
    }

    @PostMapping("/rides/{rideId}/cancel")
    public ResponseEntity<Ride> cancelRide(@PathVariable String rideId) {
        Ride ride = rideService.cancelRide(rideId, getUsername());
        return ResponseEntity.ok(ride);
    }
}

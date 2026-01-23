package org.example.rideshare.service;

import org.example.rideshare.dto.CreateRideRequest;
import org.example.rideshare.exception.BadRequestException;
import org.example.rideshare.model.Ride;
import org.example.rideshare.model.User;
import org.example.rideshare.repository.RideRepository;
import org.example.rideshare.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

class RideServiceTest {
    private RideRepository rideRepository;
    private UserRepository userRepository;
    private RideService rideService;

    @BeforeEach
    void setUp() {
        rideRepository = Mockito.mock(RideRepository.class);
        userRepository = Mockito.mock(UserRepository.class);
        rideService = new RideService();
        ReflectionTestUtils.setField(rideService, "rideRepository", rideRepository);
        ReflectionTestUtils.setField(rideService, "userRepository", userRepository);
    }

    @Test
    void rejectsIdenticalPickupAndDropLocations() {
        User rider = User.builder().id("u1").username("alice").role("ROLE_USER").build();
        when(userRepository.findByUsername("alice")).thenReturn(Optional.of(rider));

        CreateRideRequest req = new CreateRideRequest();
        req.setPickupLocation("Indiranagar");
        req.setDropLocation("indiranagar");

        assertThrows(BadRequestException.class, () -> rideService.createRide(req, "alice"));
    }

    @Test
    void enforcesParticipantCheckWhenCompletingRide() {
        User outsider = User.builder().id("u9").username("eve").role("ROLE_USER").build();
        User rider = User.builder().id("u1").username("alice").role("ROLE_USER").build();
        Ride ride = Ride.builder().id("r1").userId("u1").driverId("d1").status("ACCEPTED").build();

        when(userRepository.findByUsername("eve")).thenReturn(Optional.of(outsider));
        when(userRepository.findByUsername("alice")).thenReturn(Optional.of(rider));
        when(rideRepository.findById("r1")).thenReturn(Optional.of(ride));
        when(rideRepository.save(any(Ride.class))).thenAnswer(inv -> inv.getArgument(0));

        assertThrows(BadRequestException.class, () -> rideService.completeRide("r1", "eve"));

        Ride completed = rideService.completeRide("r1", "alice");
        assertEquals("COMPLETED", completed.getStatus());
    }
}

package org.example.rideshare.controller;

import org.example.rideshare.dto.CreateRideRequest;
import org.example.rideshare.exception.BadRequestException;
import org.example.rideshare.model.Ride;
import org.example.rideshare.model.User;
import org.example.rideshare.repository.RideRepository;
import org.example.rideshare.repository.UserRepository;
import org.example.rideshare.service.RideService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class RideControllerTest {
    private RideRepository rideRepository;
    private UserRepository userRepository;
    private RideController controller;

    @BeforeEach
    void setUp() {
        SecurityContextHolder.clearContext();
        rideRepository = mock(RideRepository.class);
        userRepository = mock(UserRepository.class);
        RideService rideService = new RideService();
        ReflectionTestUtils.setField(rideService, "rideRepository", rideRepository);
        ReflectionTestUtils.setField(rideService, "userRepository", userRepository);
        controller = new RideController(rideService);
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void rejectsUnauthenticatedRequestsCleanly() {
        CreateRideRequest req = new CreateRideRequest();
        req.setPickupLocation("A");
        req.setDropLocation("B");
        assertThrows(BadRequestException.class, () -> controller.createRide(req));
    }

    @Test
    void createsAndListsRidesForAuthenticatedUser() {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken("alice", "pw", List.of()));
        User alice = User.builder().id("u1").username("alice").role("ROLE_USER").build();
        when(userRepository.findByUsername("alice")).thenReturn(Optional.of(alice));
        when(rideRepository.save(any(Ride.class))).thenAnswer(inv -> inv.getArgument(0));

        CreateRideRequest req = new CreateRideRequest();
        req.setPickupLocation("A");
        req.setDropLocation("B");
        ResponseEntity<Ride> created = controller.createRide(req);
        assertEquals(201, created.getStatusCode().value());
        assertEquals("REQUESTED", created.getBody().getStatus());

        Ride requested = Ride.builder().id("r9").userId("u1").status("REQUESTED").build();
        when(rideRepository.findById("r9")).thenReturn(Optional.of(requested));
        ResponseEntity<Ride> cancelled = controller.cancelRide("r9");
        assertEquals(200, cancelled.getStatusCode().value());
        assertEquals("CANCELLED", cancelled.getBody().getStatus());
    }

    @Test
    void estimatesFareWithinValidBounds() {
        ResponseEntity<java.util.Map<String, Object>> ok = controller.estimateFare(5.0, 1.0);
        assertEquals(200, ok.getStatusCode().value());
        assertEquals(90.0, ok.getBody().get("estimatedFare"));
        assertThrows(BadRequestException.class, () -> controller.estimateFare(-2.0, 1.0));
    }

    @Test
    void ratesCompletedRideViaController() {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken("alice", "pw", List.of()));
        User alice = User.builder().id("u1").username("alice").role("ROLE_USER").build();
        Ride done = Ride.builder().id("r20").userId("u1").status("COMPLETED").build();
        when(userRepository.findByUsername("alice")).thenReturn(Optional.of(alice));
        when(rideRepository.findById("r20")).thenReturn(Optional.of(done));
        when(rideRepository.save(any(Ride.class))).thenAnswer(inv -> inv.getArgument(0));
        org.example.rideshare.dto.RateRideRequest req = new org.example.rideshare.dto.RateRideRequest();
        req.setRating(4);
        req.setFeedback("Good");
        ResponseEntity<Ride> resp = controller.rateRide("r20", req);
        assertEquals(200, resp.getStatusCode().value());
        assertEquals(4, resp.getBody().getRating());
    }

    @Test
    void returnsDriverRidesAndEarningsForDriverRole() {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken("drv", "pw", List.of()));
        User drv = User.builder().id("d1").username("drv").role("ROLE_DRIVER").build();
        Ride done = Ride.builder().id("r1").driverId("d1").status("COMPLETED").fareAmount(100.0).rating(5).build();
        when(userRepository.findByUsername("drv")).thenReturn(Optional.of(drv));
        when(rideRepository.findByDriverId("d1")).thenReturn(List.of(done));
        when(rideRepository.findByDriverIdAndStatus("d1", "COMPLETED")).thenReturn(List.of(done));
        assertEquals(1, controller.getDriverRides().getBody().size());
        assertEquals(100.0, controller.getDriverEarnings().getBody().getTotalEarnings());
    }

    @Test
    void fetchesRideByIdAndFiltersUserRidesByStatus() {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken("alice", "pw", List.of()));
        User alice = User.builder().id("u1").username("alice").role("ROLE_USER").build();
        Ride r = Ride.builder().id("r30").userId("u1").status("COMPLETED").build();
        when(userRepository.findByUsername("alice")).thenReturn(Optional.of(alice));
        when(rideRepository.findById("r30")).thenReturn(Optional.of(r));
        when(rideRepository.findByUserIdAndStatus("u1", "COMPLETED")).thenReturn(List.of(r));
        assertEquals("r30", controller.getRideById("r30").getBody().getId());
        assertEquals(1, controller.getUserRides("completed").getBody().size());
    }
}

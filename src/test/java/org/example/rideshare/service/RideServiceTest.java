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

import java.util.List;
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
        org.junit.jupiter.api.Assertions.assertNotNull(completed.getCompletedAt());
    }

    @Test
    void allowsOnlyRiderToCancelRequestedRide() {
        User rider = User.builder().id("u1").username("alice").role("ROLE_USER").build();
        User other = User.builder().id("u2").username("bob").role("ROLE_USER").build();
        Ride requested = Ride.builder().id("r2").userId("u1").status("REQUESTED").build();
        Ride accepted = Ride.builder().id("r3").userId("u1").status("ACCEPTED").fareAmount(200.0).build();
        Ride completed = Ride.builder().id("r4").userId("u1").status("COMPLETED").build();

        when(userRepository.findByUsername("alice")).thenReturn(Optional.of(rider));
        when(userRepository.findByUsername("bob")).thenReturn(Optional.of(other));
        when(rideRepository.findById("r2")).thenReturn(Optional.of(requested));
        when(rideRepository.findById("r3")).thenReturn(Optional.of(accepted));
        when(rideRepository.findById("r4")).thenReturn(Optional.of(completed));
        when(rideRepository.save(any(Ride.class))).thenAnswer(inv -> inv.getArgument(0));

        assertThrows(BadRequestException.class, () -> rideService.cancelRide("r2", "bob"));
        assertThrows(BadRequestException.class, () -> rideService.cancelRide("r4", "alice"));

        Ride cancelledAccepted = rideService.cancelRide("r3", "alice");
        assertEquals(40.0, cancelledAccepted.getCancellationFee());

        Ride cancelled = rideService.cancelRide("r2", "alice");
        assertEquals("CANCELLED", cancelled.getStatus());
        assertEquals(0.0, cancelled.getCancellationFee());
    }

    @Test
    void calculatesFareWhenDistanceKmProvided() {
        User rider = User.builder().id("u1").username("alice").role("ROLE_USER").build();
        when(userRepository.findByUsername("alice")).thenReturn(Optional.of(rider));
        when(rideRepository.save(any(Ride.class))).thenAnswer(inv -> inv.getArgument(0));
        CreateRideRequest req = new CreateRideRequest();
        req.setPickupLocation("A");
        req.setDropLocation("B");
        req.setDistanceKm(10.0);
        Ride created = rideService.createRide(req, "alice");
        assertEquals(150.0, created.getFareAmount());
    }

    @Test
    void ratesCompletedRideOnceAndBlocksUnauthorizedOrIncomplete() {
        User rider = User.builder().id("u1").username("alice").role("ROLE_USER").build();
        User other = User.builder().id("u2").username("bob").role("ROLE_USER").build();
        Ride completed = Ride.builder().id("r10").userId("u1").status("COMPLETED").build();
        Ride requested = Ride.builder().id("r11").userId("u1").status("REQUESTED").build();
        when(userRepository.findByUsername("alice")).thenReturn(Optional.of(rider));
        when(userRepository.findByUsername("bob")).thenReturn(Optional.of(other));
        when(rideRepository.findById("r10")).thenReturn(Optional.of(completed));
        when(rideRepository.findById("r11")).thenReturn(Optional.of(requested));
        when(rideRepository.save(any(Ride.class))).thenAnswer(inv -> inv.getArgument(0));
        assertThrows(BadRequestException.class, () -> rideService.rateRide("r10", "bob", 5, "ok"));
        assertThrows(BadRequestException.class, () -> rideService.rateRide("r11", "alice", 5, "ok"));
        Ride rated = rideService.rateRide("r10", "alice", 5, " Smooth ride ");
        assertEquals(5, rated.getRating());
        assertEquals("Smooth ride", rated.getFeedback());
        assertThrows(BadRequestException.class, () -> rideService.rateRide("r10", "alice", 4, "again"));
        Ride r2 = Ride.builder().id("r12").userId("u1").status("COMPLETED").build();
        when(rideRepository.findById("r12")).thenReturn(Optional.of(r2));
        assertThrows(BadRequestException.class, () -> rideService.rateRide("r12", "alice", 6, "too high"));
        assertThrows(BadRequestException.class, () -> rideService.rateRide("r12", "alice", 0, "too low"));
        User driver = User.builder().id("d1").username("driver1").role("ROLE_DRIVER").build();
        when(userRepository.findByUsername("driver1")).thenReturn(Optional.of(driver));
        assertThrows(BadRequestException.class, () -> rideService.rateRide("r12", "driver1", 5, "self"));
    }

    @Test
    void computesDriverEarningsAndAverageRating() {
        User driver = User.builder().id("d1").username("drv").role("ROLE_DRIVER").build();
        when(userRepository.findByUsername("drv")).thenReturn(Optional.of(driver));
        List<Ride> done = List.of(
                Ride.builder().id("a").driverId("d1").status("COMPLETED").fareAmount(120.0).rating(5).build(),
                Ride.builder().id("b").driverId("d1").status("COMPLETED").fareAmount(80.5).rating(4).build(),
                Ride.builder().id("c").driverId("d1").status("COMPLETED").fareAmount(null).rating(null).build()
        );
        when(rideRepository.findByDriverIdAndStatus("d1", "COMPLETED")).thenReturn(done);
        org.example.rideshare.dto.DriverSummaryResponse sum = rideService.getDriverSummary("drv");
        assertEquals(3, sum.getCompletedRides());
        assertEquals(200.5, sum.getTotalEarnings());
        assertEquals(4.5, sum.getAverageRating());
    }

    @Test
    void rejectsDriverAcceptingWhenAlreadyOnActiveRide() {
        User driver = User.builder().id("d1").username("drv").role("ROLE_DRIVER").build();
        Ride req = Ride.builder().id("r50").userId("u1").status("REQUESTED").build();
        Ride active = Ride.builder().id("r49").userId("u2").driverId("d1").status("ACCEPTED").build();
        when(userRepository.findByUsername("drv")).thenReturn(Optional.of(driver));
        when(rideRepository.findById("r50")).thenReturn(Optional.of(req));
        when(rideRepository.findByDriverIdAndStatus("d1", "ACCEPTED")).thenReturn(List.of(active));
        assertThrows(BadRequestException.class, () -> rideService.acceptRide("r50", "drv"));
        User rider = User.builder().id("u1").username("alice").role("ROLE_USER").build();
        when(userRepository.findByUsername("alice")).thenReturn(Optional.of(rider));
        assertThrows(BadRequestException.class, () -> rideService.getDriverRides("alice"));
        assertThrows(BadRequestException.class, () -> rideService.getDriverSummary("alice"));
    }

    @Test
    void blocksCrossUserIdorOnGetRideByIdAndValidatesStatusFilter() {
        User alice = User.builder().id("u1").username("alice").role("ROLE_USER").build();
        User drv = User.builder().id("d1").username("drv").role("ROLE_DRIVER").build();
        User eve = User.builder().id("u9").username("eve").role("ROLE_USER").build();
        Ride ride = Ride.builder().id("r7").userId("u1").driverId("d1").status("ACCEPTED").build();
        when(userRepository.findByUsername("alice")).thenReturn(Optional.of(alice));
        when(userRepository.findByUsername("drv")).thenReturn(Optional.of(drv));
        when(userRepository.findByUsername("eve")).thenReturn(Optional.of(eve));
        when(rideRepository.findById("r7")).thenReturn(Optional.of(ride));
        assertEquals("r7", rideService.getRideById("r7", "alice").getId());
        assertEquals("r7", rideService.getRideById("r7", "drv").getId());
        assertThrows(BadRequestException.class, () -> rideService.getRideById("r7", "eve"));
        assertThrows(BadRequestException.class, () -> rideService.getRideById("  ", "alice"));
        assertThrows(BadRequestException.class, () -> rideService.getUserRides("alice", "UNKNOWN"));
        when(rideRepository.findByUserIdAndStatus("u1", "ACCEPTED")).thenReturn(List.of(ride));
        assertEquals(1, rideService.getUserRides("alice", "accepted").size());
    }

    @Test
    void rejectsCreatingFourthConcurrentRequestedRide() {
        User alice = User.builder().id("u1").username("alice").role("ROLE_USER").build();
        when(userRepository.findByUsername("alice")).thenReturn(Optional.of(alice));
        when(rideRepository.findByUserIdAndStatus("u1", "REQUESTED")).thenReturn(List.of(new Ride(), new Ride(), new Ride()));
        CreateRideRequest req = new CreateRideRequest();
        req.setPickupLocation("X");
        req.setDropLocation("Y");
        assertThrows(BadRequestException.class, () -> rideService.createRide(req, "alice"));
    }
}

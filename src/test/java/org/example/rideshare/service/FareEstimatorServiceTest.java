package org.example.rideshare.service;

import org.example.rideshare.exception.BadRequestException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class FareEstimatorServiceTest {
    private final FareEstimatorService estimator = new FareEstimatorService();

    @Test
    void calculatesMinimumAndSurgedFares() {
        assertEquals(50.0, estimator.estimateFare(1.0));
        assertEquals(150.0, estimator.estimateFare(10.0));
        assertEquals(225.0, estimator.estimateFare(10.0, 1.5));
    }

    @Test
    void rejectsInvalidDistanceAndSurge() {
        assertThrows(BadRequestException.class, () -> estimator.estimateFare(0.0));
        assertThrows(BadRequestException.class, () -> estimator.estimateFare(1500.0));
        assertThrows(BadRequestException.class, () -> estimator.estimateFare(5.0, 0.8));
        assertThrows(BadRequestException.class, () -> estimator.estimateFare(5.0, 4.0));
    }

    @Test
    void calculatesCancellationFeeByStatus() {
        assertEquals(0.0, estimator.estimateCancellationFee(200.0, "REQUESTED"));
        assertEquals(40.0, estimator.estimateCancellationFee(200.0, "ACCEPTED"));
        assertEquals(50.0, estimator.estimateCancellationFee(900.0, "ACCEPTED"));
        assertEquals(15.0, estimator.estimateCancellationFee(40.0, "ACCEPTED"));
    }
}

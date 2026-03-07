package org.example.rideshare.service;

import org.example.rideshare.exception.BadRequestException;
import org.springframework.stereotype.Service;

@Service
public class FareEstimatorService {
    private static final double BASE_FARE = 30.0;
    private static final double PER_KM_RATE = 12.0;
    private static final double MIN_FARE = 50.0;

    public double estimateFare(double distanceKm) {
        return estimateFare(distanceKm, 1.0);
    }

    public double estimateFare(double distanceKm, double surgeMultiplier) {
        if (!Double.isFinite(distanceKm) || distanceKm <= 0.0 || distanceKm > 1000.0) {
            throw new BadRequestException("distanceKm must be between 0 and 1000");
        }
        if (!Double.isFinite(surgeMultiplier) || surgeMultiplier < 1.0 || surgeMultiplier > 3.0) {
            throw new BadRequestException("surgeMultiplier must be between 1.0 and 3.0");
        }
        double raw = Math.max(MIN_FARE, (BASE_FARE + distanceKm * PER_KM_RATE) * surgeMultiplier);
        return Math.round(raw * 100.0) / 100.0;
    }

    public double estimateCancellationFee(double fareAmount, String status) {
        if (!"ACCEPTED".equals(status)) {
            return 0.0;
        }
        return Math.round(Math.min(50.0, Math.max(15.0, fareAmount * 0.2)) * 100.0) / 100.0;
    }
}

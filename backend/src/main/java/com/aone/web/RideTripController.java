package com.aone.web;

import com.aone.model.*;
import com.aone.repo.*;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

/** Local rides and intercity seat bookings. */
@RestController
@RequestMapping("/api")
public class RideTripController {
    /** vehicle -> {base fare, per km} in rupees */
    static final Map<String, double[]> RATES = Map.of(
            "BIKE", new double[]{20, 8},
            "AUTO", new double[]{30, 12},
            "CAR", new double[]{50, 16});

    private final RideRepo rides;
    private final TripRepo trips;
    private final TripBookingRepo bookings;
    private final String adminKey;

    public RideTripController(RideRepo rides, TripRepo trips, TripBookingRepo bookings,
                              @Value("${aone.admin-key}") String adminKey) {
        this.rides = rides;
        this.trips = trips;
        this.bookings = bookings;
        this.adminKey = adminKey;
    }

    public record EstimateReq(double distanceKm, String vehicle) {}
    public record RideReq(String pickup, String dropoff, double distanceKm, String vehicle) {}
    public record BookReq(int seats) {}
    public record StatusReq(String status) {}

    static BigDecimal fare(double km, String vehicle) {
        double[] r = RATES.get(vehicle == null ? "" : vehicle.toUpperCase());
        if (r == null) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "vehicle must be one of " + RATES.keySet());
        if (km <= 0 || km > 100) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "distanceKm must be between 0 and 100");
        return BigDecimal.valueOf(r[0] + r[1] * km).setScale(2, RoundingMode.HALF_UP);
    }

    @PostMapping("/rides/estimate")
    public Map<String, Object> estimate(@RequestBody EstimateReq r) {
        return Map.of("vehicle", r.vehicle().toUpperCase(), "distanceKm", r.distanceKm(),
                "fare", fare(r.distanceKm(), r.vehicle()), "currency", "INR");
    }

    @PostMapping("/rides")
    public Ride book(@RequestAttribute("user") User user, @RequestBody RideReq r) {
        if (r.pickup() == null || r.pickup().isBlank() || r.dropoff() == null || r.dropoff().isBlank())
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "pickup and dropoff are required");
        Ride ride = new Ride();
        ride.userId = user.id;
        ride.pickup = r.pickup().trim();
        ride.dropoff = r.dropoff().trim();
        ride.distanceKm = r.distanceKm();
        ride.vehicle = r.vehicle().toUpperCase();
        ride.fare = fare(r.distanceKm(), r.vehicle());
        ride.status = "REQUESTED";
        ride.createdAt = LocalDateTime.now();
        return rides.save(ride);
    }

    @GetMapping("/rides")
    public List<Ride> myRides(@RequestAttribute("user") User user) {
        return rides.findByUserIdOrderByIdDesc(user.id);
    }

    @GetMapping("/rides/{id}")
    public Ride ride(@RequestAttribute("user") User user, @PathVariable Long id) {
        return rides.findById(id).filter(x -> x.userId.equals(user.id))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Ride not found"));
    }

    @PatchMapping("/admin/rides/{id}/status")
    public Ride setRideStatus(@RequestHeader(value = "X-Admin-Key", required = false) String key,
                              @PathVariable Long id, @RequestBody StatusReq r) {
        if (!adminKey.equals(key)) throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Bad admin key");
        Ride ride = rides.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Ride not found"));
        ride.status = r.status();
        return rides.save(ride);
    }

    @PostMapping("/trips/{id}/book")
    @Transactional
    public TripBooking bookTrip(@RequestAttribute("user") User user, @PathVariable Long id, @RequestBody BookReq r) {
        if (r.seats() < 1 || r.seats() > 6)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "seats must be 1-6");
        Trip t = trips.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Trip not found"));
        if (t.departAt.isBefore(LocalDateTime.now()))
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Trip already departed");
        if (t.seatsAvailable < r.seats())
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Only " + t.seatsAvailable + " seats left");
        t.seatsAvailable -= r.seats();
        trips.save(t);
        TripBooking b = new TripBooking();
        b.userId = user.id;
        b.tripId = t.id;
        b.seats = r.seats();
        b.total = t.pricePerSeat.multiply(BigDecimal.valueOf(r.seats()));
        b.status = "CONFIRMED";
        b.createdAt = LocalDateTime.now();
        return bookings.save(b);
    }

    @GetMapping("/bookings")
    public List<TripBooking> myBookings(@RequestAttribute("user") User user) {
        return bookings.findByUserIdOrderByIdDesc(user.id);
    }
}

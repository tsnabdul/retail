package com.aone.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "trip_bookings")
public class TripBooking {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;
    public Long userId;
    public Long tripId;
    public int seats;
    public BigDecimal total;
    public String status;
    public LocalDateTime createdAt;
}

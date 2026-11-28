package com.aone.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Status: REQUESTED, DRIVER_ASSIGNED, ARRIVING, IN_PROGRESS, COMPLETED, CANCELLED. */
@Entity
@Table(name = "rides")
public class Ride {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;
    public Long userId;
    public String pickup;
    public String dropoff;
    public double distanceKm;
    public String vehicle;
    public BigDecimal fare;
    public String status;
    public LocalDateTime createdAt;
}

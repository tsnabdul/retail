package com.aone.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/** A scheduled intercity departure with a fixed price per seat. */
@Entity
@Table(name = "trips")
public class Trip {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;
    public String origin;
    public String destination;
    public LocalDateTime departAt;
    public String operator;
    public int seatsAvailable;
    public BigDecimal pricePerSeat;
}

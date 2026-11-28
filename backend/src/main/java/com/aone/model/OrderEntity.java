package com.aone.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Delivery order. Status: PLACED, CONFIRMED, PREPARING, OUT_FOR_DELIVERY, DELIVERED, CANCELLED. */
@Entity
@Table(name = "orders")
public class OrderEntity {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;
    public Long userId;
    public Long vendorId;
    public String address;
    public BigDecimal subtotal;
    public BigDecimal deliveryFee;
    public BigDecimal total;
    public String status;
    public LocalDateTime createdAt;
}

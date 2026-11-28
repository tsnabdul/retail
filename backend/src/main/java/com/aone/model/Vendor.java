package com.aone.model;

import jakarta.persistence.*;

/** A restaurant, grocery store or shop. type is FOOD, GROCERY or SHOP. */
@Entity
@Table(name = "vendors")
public class Vendor {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;
    public String name;
    public String type;
    public String address;
    public double rating;
    public boolean openNow = true;
}

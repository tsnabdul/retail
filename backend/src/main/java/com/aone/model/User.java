package com.aone.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;

@Entity
@Table(name = "users")
public class User {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;
    public String name;
    @Column(unique = true, nullable = false)
    public String phone;
    @JsonIgnore
    public String passwordHash;
    @JsonIgnore @Column(unique = true)
    public String token;
}

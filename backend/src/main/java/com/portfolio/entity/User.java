package com.portfolio.entity;

import jakarta.persistence.*;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "users")
@Data
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, nullable = false, length = 50)
    private String username;

    @Column(unique = true, nullable = false)
    private String email;

    @Column(nullable = false)
    private String password;

    @Column(precision = 15, scale = 2)
    private BigDecimal balance = new BigDecimal("100000.00");

    @Column(name = "created_at")
    private LocalDateTime createdAt = LocalDateTime.now();
}

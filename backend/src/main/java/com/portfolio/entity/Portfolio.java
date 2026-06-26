package com.portfolio.entity;

import jakarta.persistence.*;
import lombok.Data;
import java.math.BigDecimal;

@Entity
@Table(name = "portfolios",
       uniqueConstraints = @UniqueConstraint(columnNames = {"user_id", "stock_id"}))
@Data
public class Portfolio {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "stock_id", nullable = false)
    private Stock stock;

    @Column(nullable = false)
    private Integer quantity = 0;

    @Column(name = "average_buy_price", precision = 10, scale = 2)
    private BigDecimal averageBuyPrice = BigDecimal.ZERO;
}

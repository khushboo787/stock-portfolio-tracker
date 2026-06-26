package com.portfolio.dto;

import com.portfolio.entity.Stock;
import jakarta.persistence.Column;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.math.BigDecimal;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class StockDTO {
    private String symbol;
    private String name;
    private BigDecimal currentPrice;
    @Column(name = "price_change")
    private BigDecimal change;
    private BigDecimal changePercent;

    public static StockDTO fromEntity(Stock stock) {
        return StockDTO.builder()
                .symbol(stock.getSymbol())
                .name(stock.getName())
                .currentPrice(stock.getCurrentPrice())
                .change(stock.getChange())
                .changePercent(stock.getChangePercent())
                .build();
    }
}

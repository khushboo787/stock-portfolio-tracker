package com.portfolio.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.portfolio.dto.StockDTO;
import com.portfolio.entity.Stock;
import com.portfolio.repository.StockRepository;
import com.portfolio.websocket.PriceWebSocketHandler;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class PriceSimulatorService {

    private static final Logger log = LoggerFactory.getLogger(PriceSimulatorService.class);
    private static final double MAX_CHANGE_PCT = 2.0;

    private final StockRepository stockRepository;
    private final PriceWebSocketHandler webSocketHandler;
    private final ObjectMapper objectMapper;
    private final Random random = new Random();

    @Scheduled(fixedRate = 5000, initialDelay = 3000)
    @Transactional
    public void simulatePriceChanges() {
        List<Stock> stocks = stockRepository.findAll();
        if (stocks.isEmpty()) return;

        for (Stock stock : stocks) {
            BigDecimal oldPrice = stock.getCurrentPrice();
            double changePct = (random.nextDouble() * MAX_CHANGE_PCT * 2) - MAX_CHANGE_PCT;
            BigDecimal change = oldPrice.multiply(BigDecimal.valueOf(changePct / 100.0));
            BigDecimal newPrice = oldPrice.add(change).max(BigDecimal.ONE);
            newPrice = newPrice.setScale(2, RoundingMode.HALF_UP);

            stock.setChange(newPrice.subtract(oldPrice).setScale(2, RoundingMode.HALF_UP));
            stock.setChangePercent(BigDecimal.valueOf(changePct).setScale(2, RoundingMode.HALF_UP));
            stock.setCurrentPrice(newPrice);
            stock.setUpdatedAt(LocalDateTime.now());
        }

        stockRepository.saveAll(stocks);
        broadcast(stocks);
    }

    private void broadcast(List<Stock> stocks) {
        try {
            List<StockDTO> dtos = stocks.stream()
                    .map(StockDTO::fromEntity)
                    .collect(Collectors.toList());

            Map<String, Object> payload = new HashMap<>();
            payload.put("type", "PRICE_UPDATE");
            payload.put("stocks", dtos);

            webSocketHandler.broadcastPrices(objectMapper.writeValueAsString(payload));
        } catch (JsonProcessingException e) {
            log.error("Failed to serialize price update: {}", e.getMessage());
        }
    }
}

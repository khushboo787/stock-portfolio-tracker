package com.portfolio.service;

import com.portfolio.dto.StockDTO;
import com.portfolio.entity.Stock;
import com.portfolio.repository.StockRepository;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class StockService {

    private static final Logger log = LoggerFactory.getLogger(StockService.class);
    private final StockRepository stockRepository;

    @PostConstruct
    public void initializeStocks() {
        if (stockRepository.count() > 0) return;

        List<Stock> stocks = List.of(
            stock("RELIANCE",   "Reliance Industries Ltd",       "2500.00"),
            stock("TCS",        "Tata Consultancy Services",     "3800.00"),
            stock("INFY",       "Infosys Limited",               "1500.00"),
            stock("HDFC",       "HDFC Bank",                     "1600.00"),
            stock("WIPRO",      "Wipro Limited",                  "450.00"),
            stock("BAJFINANCE", "Bajaj Finance",                 "6800.00"),
            stock("MARUTI",     "Maruti Suzuki India",          "10500.00"),
            stock("TATAMOTORS", "Tata Motors",                    "850.00"),
            stock("ICICIBANK",  "ICICI Bank",                    "1100.00"),
            stock("SBIN",       "State Bank of India",            "750.00")
        );

        stockRepository.saveAll(stocks);
        log.info("Initialized {} stocks", stocks.size());
    }

    private Stock stock(String symbol, String name, String price) {
        Stock s = new Stock();
        s.setSymbol(symbol);
        s.setName(name);
        s.setCurrentPrice(new BigDecimal(price));
        s.setChange(BigDecimal.ZERO);
        s.setChangePercent(BigDecimal.ZERO);
        return s;
    }

    public List<StockDTO> getAllStocks() {
        return stockRepository.findAll().stream()
                .map(StockDTO::fromEntity)
                .collect(Collectors.toList());
    }
}

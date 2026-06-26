package com.portfolio.controller;

import com.portfolio.dto.*;
import com.portfolio.service.PortfolioService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/portfolio")
@RequiredArgsConstructor
@Tag(name = "Portfolio", description = "Portfolio management endpoints")
@SecurityRequirement(name = "bearerAuth")
public class PortfolioController {

    private final PortfolioService portfolioService;

    @PostMapping("/buy")
    @Operation(summary = "Buy a stock")
    public ResponseEntity<Map<String, String>> buy(
            @Valid @RequestBody TradeRequest request,
            Authentication auth) {
        portfolioService.buyStock(auth.getName(), request);
        return ResponseEntity.ok(Map.of("message", "Successfully bought " + request.getQuantity()
                + " shares of " + request.getSymbol()));
    }

    @PostMapping("/sell")
    @Operation(summary = "Sell a stock")
    public ResponseEntity<Map<String, String>> sell(
            @Valid @RequestBody TradeRequest request,
            Authentication auth) {
        portfolioService.sellStock(auth.getName(), request);
        return ResponseEntity.ok(Map.of("message", "Successfully sold " + request.getQuantity()
                + " shares of " + request.getSymbol()));
    }

    @GetMapping
    @Operation(summary = "Get my portfolio holdings with current P&L")
    public ResponseEntity<List<PortfolioItemDTO>> getPortfolio(Authentication auth) {
        return ResponseEntity.ok(portfolioService.getPortfolio(auth.getName()));
    }

    @GetMapping("/history")
    @Operation(summary = "Get transaction history")
    public ResponseEntity<List<TransactionDTO>> getHistory(Authentication auth) {
        return ResponseEntity.ok(portfolioService.getHistory(auth.getName()));
    }

    @GetMapping("/stats")
    @Operation(summary = "Get portfolio stats: total invested, current value, P&L")
    public ResponseEntity<PortfolioStatsDTO> getStats(Authentication auth) {
        return ResponseEntity.ok(portfolioService.getStats(auth.getName()));
    }
}

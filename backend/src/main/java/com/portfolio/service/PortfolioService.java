package com.portfolio.service;

import com.portfolio.dto.PortfolioItemDTO;
import com.portfolio.dto.PortfolioStatsDTO;
import com.portfolio.dto.TradeRequest;
import com.portfolio.dto.TransactionDTO;
import com.portfolio.entity.*;
import com.portfolio.exception.BusinessException;
import com.portfolio.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class PortfolioService {

    private final PortfolioRepository portfolioRepository;
    private final StockRepository stockRepository;
    private final UserRepository userRepository;
    private final TransactionRepository transactionRepository;

    @Transactional
    public void buyStock(String username, TradeRequest request) {
        User user = getUser(username);
        Stock stock = getStock(request.getSymbol());

        BigDecimal totalCost = stock.getCurrentPrice()
                .multiply(BigDecimal.valueOf(request.getQuantity()));

        if (user.getBalance().compareTo(totalCost) < 0) {
            throw new BusinessException(String.format(
                "Insufficient balance. Required: ₹%.2f, Available: ₹%.2f",
                totalCost, user.getBalance()));
        }

        user.setBalance(user.getBalance().subtract(totalCost));
        userRepository.save(user);

        Portfolio holding = portfolioRepository.findByUserAndStock(user, stock)
                .orElse(new Portfolio());
        holding.setUser(user);
        holding.setStock(stock);

        int oldQty = holding.getQuantity();
        BigDecimal oldAvg = holding.getAverageBuyPrice();
        int newQty = oldQty + request.getQuantity();

        BigDecimal newAvg = oldAvg.multiply(BigDecimal.valueOf(oldQty))
                .add(stock.getCurrentPrice().multiply(BigDecimal.valueOf(request.getQuantity())))
                .divide(BigDecimal.valueOf(newQty), 2, RoundingMode.HALF_UP);

        holding.setQuantity(newQty);
        holding.setAverageBuyPrice(newAvg);
        portfolioRepository.save(holding);

        recordTransaction(user, stock, Transaction.TransactionType.BUY,
                request.getQuantity(), stock.getCurrentPrice(), totalCost);
    }

    @Transactional
    public void sellStock(String username, TradeRequest request) {
        User user = getUser(username);
        Stock stock = getStock(request.getSymbol());

        Portfolio holding = portfolioRepository.findByUserAndStock(user, stock)
                .orElseThrow(() -> new BusinessException("You don't hold any shares of " + request.getSymbol()));

        if (holding.getQuantity() < request.getQuantity()) {
            throw new BusinessException(String.format(
                "Insufficient shares. You hold %d, tried to sell %d",
                holding.getQuantity(), request.getQuantity()));
        }

        BigDecimal saleAmount = stock.getCurrentPrice()
                .multiply(BigDecimal.valueOf(request.getQuantity()));

        user.setBalance(user.getBalance().add(saleAmount));
        userRepository.save(user);

        int remaining = holding.getQuantity() - request.getQuantity();
        if (remaining == 0) {
            portfolioRepository.delete(holding);
        } else {
            holding.setQuantity(remaining);
            portfolioRepository.save(holding);
        }

        recordTransaction(user, stock, Transaction.TransactionType.SELL,
                request.getQuantity(), stock.getCurrentPrice(), saleAmount);
    }

    @Transactional(readOnly = true)
    public List<PortfolioItemDTO> getPortfolio(String username) {
        User user = getUser(username);
        return portfolioRepository.findByUser(user).stream()
                .map(h -> {
                    BigDecimal currentValue = h.getStock().getCurrentPrice()
                            .multiply(BigDecimal.valueOf(h.getQuantity()));
                    BigDecimal invested = h.getAverageBuyPrice()
                            .multiply(BigDecimal.valueOf(h.getQuantity()));
                    BigDecimal pnl = currentValue.subtract(invested);
                    BigDecimal pnlPct = invested.compareTo(BigDecimal.ZERO) > 0
                            ? pnl.divide(invested, 4, RoundingMode.HALF_UP)
                                  .multiply(BigDecimal.valueOf(100))
                            : BigDecimal.ZERO;

                    return PortfolioItemDTO.builder()
                            .symbol(h.getStock().getSymbol())
                            .name(h.getStock().getName())
                            .quantity(h.getQuantity())
                            .averageBuyPrice(h.getAverageBuyPrice())
                            .currentPrice(h.getStock().getCurrentPrice())
                            .currentValue(currentValue.setScale(2, RoundingMode.HALF_UP))
                            .investedValue(invested.setScale(2, RoundingMode.HALF_UP))
                            .pnl(pnl.setScale(2, RoundingMode.HALF_UP))
                            .pnlPercent(pnlPct.setScale(2, RoundingMode.HALF_UP))
                            .build();
                })
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<TransactionDTO> getHistory(String username) {
        User user = getUser(username);
        return transactionRepository.findByUserOrderByCreatedAtDesc(user).stream()
                .map(t -> TransactionDTO.builder()
                        .id(t.getId())
                        .symbol(t.getStock().getSymbol())
                        .name(t.getStock().getName())
                        .type(t.getType().name())
                        .quantity(t.getQuantity())
                        .price(t.getPrice())
                        .totalAmount(t.getTotalAmount())
                        .createdAt(t.getCreatedAt())
                        .build())
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public PortfolioStatsDTO getStats(String username) {
        User user = getUser(username);
        List<com.portfolio.entity.Portfolio> holdings = portfolioRepository.findByUser(user);

        BigDecimal totalInvested = holdings.stream()
                .map(h -> h.getAverageBuyPrice().multiply(BigDecimal.valueOf(h.getQuantity())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal currentValue = holdings.stream()
                .map(h -> h.getStock().getCurrentPrice().multiply(BigDecimal.valueOf(h.getQuantity())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal pnl = currentValue.subtract(totalInvested);
        BigDecimal pnlPct = totalInvested.compareTo(BigDecimal.ZERO) > 0
                ? pnl.divide(totalInvested, 4, RoundingMode.HALF_UP).multiply(BigDecimal.valueOf(100))
                : BigDecimal.ZERO;

        return PortfolioStatsDTO.builder()
                .totalInvested(totalInvested.setScale(2, RoundingMode.HALF_UP))
                .currentValue(currentValue.setScale(2, RoundingMode.HALF_UP))
                .pnl(pnl.setScale(2, RoundingMode.HALF_UP))
                .pnlPercent(pnlPct.setScale(2, RoundingMode.HALF_UP))
                .numberOfStocks(holdings.size())
                .availableBalance(user.getBalance())
                .build();
    }

    private void recordTransaction(User user, Stock stock, Transaction.TransactionType type,
                                   int qty, BigDecimal price, BigDecimal total) {
        Transaction tx = new Transaction();
        tx.setUser(user);
        tx.setStock(stock);
        tx.setType(type);
        tx.setQuantity(qty);
        tx.setPrice(price);
        tx.setTotalAmount(total);
        transactionRepository.save(tx);
    }

    private User getUser(String username) {
        return userRepository.findByUsername(username)
                .orElseThrow(() -> new BusinessException("User not found"));
    }

    private Stock getStock(String symbol) {
        return stockRepository.findBySymbol(symbol.toUpperCase())
                .orElseThrow(() -> new BusinessException("Stock not found: " + symbol));
    }
}

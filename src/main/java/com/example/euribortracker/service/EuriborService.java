package com.example.euribortracker.service;

import com.example.euribortracker.domain.model.EuriborRate;
import com.example.euribortracker.domain.model.EuriborTenor;
import com.example.euribortracker.domain.repository.EuriborRateRepository;
import com.example.euribortracker.integration.ecb.EcbApiClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
public class EuriborService {

    private static final Logger logger = LoggerFactory.getLogger(EuriborService.class);

    private final EuriborRateRepository repository;
    private final EcbApiClient ecbApiClient;

    public EuriborService(EuriborRateRepository repository, EcbApiClient ecbApiClient) {
        this.repository = repository;
        this.ecbApiClient = ecbApiClient;
    }

    @Transactional(readOnly = true)
    @Cacheable(value = "latestRate", key = "#tenor.name()")
    public Optional<EuriborRate> getLatestRate(EuriborTenor tenor) {
        return repository.findLatestByTenor(tenor);
    }

    @Transactional(readOnly = true)
    @Cacheable(value = "latestRates")
    public Map<EuriborTenor, EuriborRate> getLatestRates() {
        Map<EuriborTenor, EuriborRate> rates = new EnumMap<>(EuriborTenor.class);
        for (EuriborTenor tenor : EuriborTenor.values()) {
            repository.findLatestByTenor(tenor).ifPresent(rate -> rates.put(tenor, rate));
        }
        return rates;
    }

    @Transactional(readOnly = true)
    public BigDecimal getCurrentRate(EuriborTenor tenor) {
        return getLatestRate(tenor)
                .map(EuriborRate::getRate)
                .orElse(BigDecimal.ZERO);
    }

    @Transactional(readOnly = true)
    @Cacheable(value = "rateHistory", key = "#tenor.name() + '-' + #startDate + '-' + #endDate")
    public List<EuriborRate> getRateHistory(EuriborTenor tenor, LocalDate startDate, LocalDate endDate) {
        return repository.findByTenorAndDateBetweenOrderByDateAsc(tenor, startDate, endDate);
    }

    @Transactional(readOnly = true)
    public List<EuriborRate> getRecentRates(EuriborTenor tenor, int days) {
        LocalDate endDate = LocalDate.now();
        LocalDate startDate = endDate.minusDays(days);
        return getRateHistory(tenor, startDate, endDate);
    }

    @Transactional(readOnly = true)
    public List<EuriborRate> getRatesForPeriod(LocalDate startDate, LocalDate endDate) {
        return repository.findByDateBetweenOrderByDateAscTenorAsc(startDate, endDate);
    }

    @Transactional
    @CacheEvict(value = {"latestRate", "latestRates", "rateHistory"}, allEntries = true)
    public EuriborRate saveRate(EuriborRate rate) {
        if (repository.existsByTenorAndDate(rate.getTenor(), rate.getDate())) {
            logger.debug("Rate already exists for {} on {}", rate.getTenor(), rate.getDate());
            return repository.findByTenorAndDateBetweenOrderByDateAsc(
                    rate.getTenor(), rate.getDate(), rate.getDate()
            ).stream().findFirst().orElse(rate);
        }
        return repository.save(rate);
    }

    @Transactional
    @CacheEvict(value = {"latestRate", "latestRates", "rateHistory"}, allEntries = true)
    public List<EuriborRate> saveRates(List<EuriborRate> rates) {
        return rates.stream()
                .filter(rate -> !repository.existsByTenorAndDate(rate.getTenor(), rate.getDate()))
                .map(repository::save)
                .toList();
    }

    public void refreshRatesFromEcb(EuriborTenor tenor, LocalDate startDate, LocalDate endDate) {
        ecbApiClient.fetchRates(tenor, startDate, endDate)
                .subscribe(
                        this::saveRates,
                        error -> logger.error("Failed to refresh rates for {}: {}", tenor, error.getMessage())
                );
    }

    @Transactional(readOnly = true)
    public boolean hasRecentData() {
        LocalDate thirtyDaysAgo = LocalDate.now().minusDays(30);
        return repository.countDistinctDatesSince(thirtyDaysAgo) > 0;
    }

    @Transactional(readOnly = true)
    public Optional<LocalDate> getLatestRateDate() {
        return repository.findAllLatest().stream()
                .map(EuriborRate::getDate)
                .findFirst();
    }
}

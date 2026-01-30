package com.example.euribortracker.integration.ecb;

import com.example.euribortracker.domain.model.EuriborRate;
import com.example.euribortracker.domain.model.EuriborTenor;
import com.example.euribortracker.domain.repository.EuriborRateRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.List;

@Component
public class RateUpdateScheduler {

    private static final Logger logger = LoggerFactory.getLogger(RateUpdateScheduler.class);

    private final EcbApiClient ecbApiClient;
    private final EuriborRateRepository repository;

    public RateUpdateScheduler(EcbApiClient ecbApiClient, EuriborRateRepository repository) {
        this.ecbApiClient = ecbApiClient;
        this.repository = repository;
    }

    @Scheduled(cron = "0 0 11 * * MON-FRI")
    public void updateRatesDaily() {
        logger.info("Starting scheduled rate update");
        updateRates();
    }

    public void updateRates() {
        LocalDate endDate = LocalDate.now();
        LocalDate startDate = endDate.minusDays(7);

        for (EuriborTenor tenor : EuriborTenor.values()) {
            try {
                updateRatesForTenor(tenor, startDate, endDate);
            } catch (Exception e) {
                logger.error("Error updating rates for {}: {}", tenor, e.getMessage());
            }
        }
    }

    private void updateRatesForTenor(EuriborTenor tenor, LocalDate startDate, LocalDate endDate) {
        ecbApiClient.fetchRates(tenor, startDate, endDate)
                .subscribe(
                        rates -> saveNewRates(rates, tenor),
                        error -> logger.error("Failed to fetch rates for {}: {}", tenor, error.getMessage())
                );
    }

    private void saveNewRates(List<EuriborRate> rates, EuriborTenor tenor) {
        int savedCount = 0;
        for (EuriborRate rate : rates) {
            if (!repository.existsByTenorAndDate(rate.getTenor(), rate.getDate())) {
                repository.save(rate);
                savedCount++;
            }
        }
        if (savedCount > 0) {
            logger.info("Saved {} new rates for {}", savedCount, tenor);
        }
    }

    public void fetchHistoricalRates(int years) {
        LocalDate endDate = LocalDate.now();
        LocalDate startDate = endDate.minusYears(years);

        logger.info("Fetching historical rates from {} to {}", startDate, endDate);

        for (EuriborTenor tenor : EuriborTenor.values()) {
            try {
                List<EuriborRate> rates = ecbApiClient.fetchRatesBlocking(tenor, startDate, endDate);
                saveNewRates(rates, tenor);
            } catch (Exception e) {
                logger.error("Error fetching historical rates for {}: {}", tenor, e.getMessage());
            }
        }
    }
}

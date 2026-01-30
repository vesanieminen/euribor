package com.example.euribortracker.integration.ecb;

import com.example.euribortracker.domain.model.EuriborRate;
import com.example.euribortracker.domain.model.EuriborTenor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;
import reactor.core.publisher.Mono;

import java.time.Duration;
import java.time.LocalDate;
import java.util.List;

@Service
public class EcbApiClient {

    private static final Logger logger = LoggerFactory.getLogger(EcbApiClient.class);
    private static final Duration TIMEOUT = Duration.ofSeconds(30);

    private final WebClient webClient;
    private final EcbResponseParser responseParser;

    public EcbApiClient(WebClient ecbWebClient, EcbResponseParser responseParser) {
        this.webClient = ecbWebClient;
        this.responseParser = responseParser;
    }

    public Mono<List<EuriborRate>> fetchRates(EuriborTenor tenor, LocalDate startDate, LocalDate endDate) {
        String seriesKey = tenor.getEcbSeriesKey().replace("FM.", "");

        logger.info("Fetching {} rates from {} to {}", tenor.getDisplayName(), startDate, endDate);

        return webClient.get()
                .uri(uriBuilder -> uriBuilder
                        .path("/data/FM/{key}")
                        .queryParam("startPeriod", startDate.toString())
                        .queryParam("endPeriod", endDate.toString())
                        .queryParam("format", "csvdata")
                        .build(seriesKey))
                .retrieve()
                .bodyToMono(String.class)
                .timeout(TIMEOUT)
                .map(csv -> responseParser.parseCsvResponse(csv, tenor))
                .doOnSuccess(rates -> logger.info("Successfully fetched {} rates for {}", rates.size(), tenor))
                .doOnError(e -> logger.error("Error fetching rates for {}: {}", tenor, e.getMessage()))
                .onErrorReturn(WebClientResponseException.class, List.of())
                .onErrorReturn(Exception.class, List.of());
    }

    @Cacheable(value = "ecbRates", key = "#tenor.name() + '-' + #startDate + '-' + #endDate")
    public List<EuriborRate> fetchRatesBlocking(EuriborTenor tenor, LocalDate startDate, LocalDate endDate) {
        return fetchRates(tenor, startDate, endDate)
                .block(TIMEOUT.plusSeconds(5));
    }

    public Mono<List<EuriborRate>> fetchAllTenorRates(LocalDate startDate, LocalDate endDate) {
        return Mono.zip(
                fetchRates(EuriborTenor.ONE_MONTH, startDate, endDate),
                fetchRates(EuriborTenor.THREE_MONTH, startDate, endDate),
                fetchRates(EuriborTenor.SIX_MONTH, startDate, endDate),
                fetchRates(EuriborTenor.TWELVE_MONTH, startDate, endDate)
        ).map(tuple -> {
            List<EuriborRate> allRates = new java.util.ArrayList<>();
            allRates.addAll(tuple.getT1());
            allRates.addAll(tuple.getT2());
            allRates.addAll(tuple.getT3());
            allRates.addAll(tuple.getT4());
            return allRates;
        });
    }

    public Mono<List<EuriborRate>> fetchRecentRates(int days) {
        LocalDate endDate = LocalDate.now();
        LocalDate startDate = endDate.minusDays(days);
        return fetchAllTenorRates(startDate, endDate);
    }
}

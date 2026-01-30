package com.example.euribortracker.integration.scraper;

import com.example.euribortracker.domain.model.EuriborRate;
import com.example.euribortracker.domain.model.EuriborTenor;
import com.example.euribortracker.domain.repository.EuriborRateRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class EuriborRatesScraper {

    private static final Logger logger = LoggerFactory.getLogger(EuriborRatesScraper.class);
    private static final String BASE_URL = "https://www.euribor-rates.eu";

    private static final Pattern DATE_RATE_PATTERN = Pattern.compile(
            "<tr>\\s*<td>\\s*(\\d{1,2}/\\d{1,2}/\\d{4})\\s*</td>\\s*<td[^>]*>\\s*(-?[\\d.,]+)\\s*%\\s*</td>\\s*</tr>",
            Pattern.CASE_INSENSITIVE
    );

    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("M/d/yyyy", Locale.US);

    private final WebClient webClient;
    private final EuriborRateRepository repository;

    public EuriborRatesScraper(EuriborRateRepository repository) {
        this.repository = repository;
        this.webClient = WebClient.builder()
                .baseUrl(BASE_URL)
                .defaultHeader("User-Agent", "Mozilla/5.0 (compatible; EuriborTracker/1.0)")
                .defaultHeader("Accept", "text/html")
                .codecs(configurer -> configurer.defaultCodecs().maxInMemorySize(5 * 1024 * 1024))
                .build();
    }

    @Scheduled(cron = "0 30 11 * * MON-FRI")
    public void scrapeDaily() {
        logger.info("Starting scheduled daily scrape of Euribor rates");
        scrapeAllTenors();
    }

    public void scrapeAllTenors() {
        for (TenorConfig config : getTenorConfigs()) {
            try {
                scrapeRatesForTenor(config);
                Thread.sleep(1000);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                logger.warn("Scraping interrupted");
                break;
            } catch (Exception e) {
                logger.error("Error scraping {}: {}", config.tenor(), e.getMessage());
            }
        }
    }

    private void scrapeRatesForTenor(TenorConfig config) {
        String url = "/en/current-euribor-rates/" + config.id() + "/euribor-rate-" + config.urlSuffix() + "/";

        logger.info("Scraping {} from {}", config.tenor().getDisplayName(), url);

        try {
            String html = webClient.get()
                    .uri(url)
                    .retrieve()
                    .bodyToMono(String.class)
                    .block();

            if (html == null || html.isEmpty()) {
                logger.warn("Empty response for {}", config.tenor());
                return;
            }

            List<EuriborRate> rates = parseRatesFromHtml(html, config.tenor());
            int savedCount = saveNewRates(rates);

            logger.info("Scraped {} rates for {}, saved {} new", rates.size(), config.tenor(), savedCount);
        } catch (Exception e) {
            logger.error("Failed to scrape {}: {}", config.tenor(), e.getMessage());
        }
    }

    private List<EuriborRate> parseRatesFromHtml(String html, EuriborTenor tenor) {
        List<EuriborRate> rates = new ArrayList<>();

        String relevantSection = extractDailyRatesSection(html);

        Matcher matcher = DATE_RATE_PATTERN.matcher(relevantSection);

        while (matcher.find()) {
            try {
                String dateStr = matcher.group(1);
                String rateStr = matcher.group(2).replace(",", ".");

                LocalDate date = LocalDate.parse(dateStr, DATE_FORMATTER);
                BigDecimal rate = new BigDecimal(rateStr);

                rates.add(new EuriborRate(tenor, rate, date, "euribor-rates.eu"));
            } catch (DateTimeParseException | NumberFormatException e) {
                logger.debug("Could not parse: {} - {}", matcher.group(0), e.getMessage());
            }
        }

        return rates;
    }

    private String extractDailyRatesSection(String html) {
        String lowerHtml = html.toLowerCase();
        int byDayIndex = lowerHtml.indexOf(">by day<");

        if (byDayIndex == -1) {
            byDayIndex = lowerHtml.indexOf("by day");
        }

        if (byDayIndex == -1) {
            return html;
        }

        int startIndex = Math.max(0, byDayIndex - 100);
        int endIndex = Math.min(byDayIndex + 2000, html.length());

        int byMonthIndex = lowerHtml.indexOf(">by month<", byDayIndex);
        if (byMonthIndex == -1) {
            byMonthIndex = lowerHtml.indexOf("by month", byDayIndex + 10);
        }

        if (byMonthIndex > byDayIndex && byMonthIndex < endIndex) {
            endIndex = byMonthIndex;
        }

        return html.substring(startIndex, endIndex);
    }

    private int saveNewRates(List<EuriborRate> rates) {
        int savedCount = 0;
        for (EuriborRate rate : rates) {
            if (!repository.existsByTenorAndDate(rate.getTenor(), rate.getDate())) {
                repository.save(rate);
                savedCount++;
            }
        }
        return savedCount;
    }

    public LocalDate getLatestScrapedDate(EuriborTenor tenor) {
        return repository.findLatestByTenor(tenor)
                .map(EuriborRate::getDate)
                .orElse(null);
    }

    private List<TenorConfig> getTenorConfigs() {
        return List.of(
                new TenorConfig(EuriborTenor.ONE_MONTH, "1", "1-month"),
                new TenorConfig(EuriborTenor.THREE_MONTH, "2", "3-months"),
                new TenorConfig(EuriborTenor.SIX_MONTH, "3", "6-months"),
                new TenorConfig(EuriborTenor.TWELVE_MONTH, "4", "12-months")
        );
    }

    private record TenorConfig(EuriborTenor tenor, String id, String urlSuffix) {}
}

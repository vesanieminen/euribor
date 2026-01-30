package com.example.euribortracker.config;

import com.example.euribortracker.domain.model.EuriborRate;
import com.example.euribortracker.domain.model.EuriborTenor;
import com.example.euribortracker.domain.repository.EuriborRateRepository;
import com.example.euribortracker.integration.scraper.EuriborRatesScraper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Configuration
public class DataInitializer {

    private static final Logger logger = LoggerFactory.getLogger(DataInitializer.class);

    @Bean
    public CommandLineRunner initializeData(EuriborRateRepository repository,
                                            EuriborRatesScraper scraper) {
        return args -> {
            if (repository.count() == 0) {
                logger.info("Database is empty, loading historical data from CSV...");
                int loaded = loadHistoricalDataFromCsv(repository);
                if (loaded > 0) {
                    logger.info("Loaded {} historical rate records from CSV", loaded);
                } else {
                    logger.info("No CSV data found, initializing with sample data...");
                    seedSampleData(repository);
                }
            } else {
                logger.info("Database already contains {} rate records", repository.count());
            }

            logger.info("Scraping latest daily rates from euribor-rates.eu...");
            try {
                scraper.scrapeAllTenors();
            } catch (Exception e) {
                logger.warn("Could not scrape daily rates: {}", e.getMessage());
            }
        };
    }

    private int loadHistoricalDataFromCsv(EuriborRateRepository repository) {
        int count = 0;
        List<EuriborRate> rates = new ArrayList<>();

        Resource resource = new FileSystemResource("data/euribor-historical.csv");
        if (!resource.exists()) {
            resource = new ClassPathResource("euribor-historical.csv");
        }

        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(resource.getInputStream(), StandardCharsets.UTF_8))) {

            String line = reader.readLine();
            while ((line = reader.readLine()) != null) {
                try {
                    String[] parts = line.split(",");
                    if (parts.length >= 3) {
                        LocalDate date = LocalDate.parse(parts[0]);
                        EuriborTenor tenor = parseTenor(parts[1]);
                        BigDecimal rate = new BigDecimal(parts[2]);

                        if (tenor != null) {
                            rates.add(new EuriborRate(tenor, rate, date, "euribor-rates.eu"));
                            count++;

                            if (rates.size() >= 500) {
                                repository.saveAll(rates);
                                rates.clear();
                            }
                        }
                    }
                } catch (Exception e) {
                    logger.debug("Could not parse line: {} - {}", line, e.getMessage());
                }
            }

            if (!rates.isEmpty()) {
                repository.saveAll(rates);
            }

        } catch (Exception e) {
            logger.warn("Could not load historical CSV: {}", e.getMessage());
        }

        return count;
    }

    private EuriborTenor parseTenor(String tenorStr) {
        return switch (tenorStr.trim()) {
            case "1M" -> EuriborTenor.ONE_MONTH;
            case "3M" -> EuriborTenor.THREE_MONTH;
            case "6M" -> EuriborTenor.SIX_MONTH;
            case "12M" -> EuriborTenor.TWELVE_MONTH;
            default -> null;
        };
    }

    private void seedSampleData(EuriborRateRepository repository) {
        List<EuriborRate> rates = new ArrayList<>();

        Object[][] sampleData = {
                {"2025-01-28", 2.842, 2.658, 2.528, 2.482},
                {"2025-01-27", 2.845, 2.661, 2.531, 2.485},
                {"2025-01-24", 2.848, 2.664, 2.534, 2.488},
                {"2025-01-23", 2.851, 2.667, 2.537, 2.491},
                {"2025-01-22", 2.854, 2.670, 2.540, 2.494},
                {"2025-01-21", 2.857, 2.673, 2.543, 2.497},
                {"2025-01-20", 2.860, 2.676, 2.546, 2.500},
                {"2025-01-17", 2.863, 2.679, 2.549, 2.503},
                {"2025-01-16", 2.866, 2.682, 2.552, 2.506},
                {"2025-01-15", 2.869, 2.685, 2.555, 2.509},
                {"2025-01-14", 2.872, 2.688, 2.558, 2.512},
                {"2025-01-13", 2.875, 2.691, 2.561, 2.515},
                {"2025-01-10", 2.878, 2.694, 2.564, 2.518},
                {"2025-01-09", 2.881, 2.697, 2.567, 2.521},
                {"2025-01-08", 2.884, 2.700, 2.570, 2.524},
                {"2025-01-07", 2.887, 2.703, 2.573, 2.527},
                {"2025-01-06", 2.890, 2.706, 2.576, 2.530},
                {"2025-01-03", 2.893, 2.709, 2.579, 2.533},
                {"2025-01-02", 2.896, 2.712, 2.582, 2.536},
                {"2024-12-31", 2.899, 2.715, 2.585, 2.539},
                {"2024-12-30", 2.902, 2.718, 2.588, 2.542},
                {"2024-12-27", 2.905, 2.721, 2.591, 2.545},
                {"2024-12-24", 2.908, 2.724, 2.594, 2.548},
                {"2024-12-23", 2.911, 2.727, 2.597, 2.551},
                {"2024-12-20", 2.914, 2.730, 2.600, 2.554},
                {"2024-12-19", 2.917, 2.733, 2.603, 2.557},
                {"2024-12-18", 2.920, 2.736, 2.606, 2.560},
                {"2024-12-17", 2.923, 2.739, 2.609, 2.563},
                {"2024-12-16", 2.926, 2.742, 2.612, 2.566},
                {"2024-12-13", 2.929, 2.745, 2.615, 2.569},
        };

        EuriborTenor[] tenors = {
                EuriborTenor.ONE_MONTH,
                EuriborTenor.THREE_MONTH,
                EuriborTenor.SIX_MONTH,
                EuriborTenor.TWELVE_MONTH
        };

        for (Object[] row : sampleData) {
            LocalDate date = LocalDate.parse((String) row[0]);
            for (int i = 0; i < tenors.length; i++) {
                double rateValue = (Double) row[i + 1];
                rates.add(new EuriborRate(
                        tenors[i],
                        BigDecimal.valueOf(rateValue),
                        date,
                        "Sample"
                ));
            }
        }

        addHistoricalData(rates);

        repository.saveAll(rates);
        logger.info("Saved {} sample rate records", rates.size());
    }

    private void addHistoricalData(List<EuriborRate> rates) {
        Object[][] historicalData = {
                {"2024-11-29", 2.967, 2.855, 2.712, 2.617},
                {"2024-10-31", 3.052, 2.963, 2.867, 2.691},
                {"2024-09-30", 3.190, 3.127, 3.022, 2.803},
                {"2024-08-30", 3.524, 3.478, 3.349, 3.072},
                {"2024-07-31", 3.639, 3.645, 3.542, 3.290},
                {"2024-06-28", 3.669, 3.707, 3.644, 3.455},
                {"2024-05-31", 3.802, 3.813, 3.787, 3.680},
                {"2024-04-30", 3.883, 3.885, 3.862, 3.777},
                {"2024-03-28", 3.906, 3.923, 3.901, 3.744},
                {"2024-02-29", 3.905, 3.940, 3.901, 3.672},
                {"2024-01-31", 3.915, 3.925, 3.892, 3.609},
                {"2023-12-29", 3.920, 3.930, 3.861, 3.513},
                {"2023-11-30", 3.921, 3.972, 4.006, 3.683},
                {"2023-10-31", 3.924, 4.012, 4.115, 4.022},
                {"2023-09-29", 3.866, 3.964, 4.129, 4.149},
                {"2023-06-30", 3.536, 3.584, 3.843, 4.007},
                {"2023-03-31", 2.904, 2.911, 3.267, 3.647},
                {"2022-12-30", 2.132, 2.132, 2.693, 3.337},
                {"2022-09-30", 0.961, 1.270, 1.802, 2.233},
                {"2022-06-30", -0.494, -0.204, 0.253, 0.852},
                {"2022-03-31", -0.539, -0.446, -0.237, 0.093},
                {"2021-12-31", -0.579, -0.572, -0.546, -0.502},
                {"2021-06-30", -0.561, -0.543, -0.513, -0.484},
                {"2020-12-31", -0.557, -0.545, -0.526, -0.497},
                {"2020-06-30", -0.488, -0.415, -0.336, -0.225},
                {"2019-12-31", -0.453, -0.383, -0.324, -0.249},
        };

        EuriborTenor[] tenors = {
                EuriborTenor.ONE_MONTH,
                EuriborTenor.THREE_MONTH,
                EuriborTenor.SIX_MONTH,
                EuriborTenor.TWELVE_MONTH
        };

        for (Object[] row : historicalData) {
            LocalDate date = LocalDate.parse((String) row[0]);
            for (int i = 0; i < tenors.length; i++) {
                double rateValue = (Double) row[i + 1];
                rates.add(new EuriborRate(
                        tenors[i],
                        BigDecimal.valueOf(rateValue),
                        date,
                        "Sample"
                ));
            }
        }
    }
}

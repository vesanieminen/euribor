package com.example.euribortracker.integration.ecb;

import com.example.euribortracker.domain.model.EuriborRate;
import com.example.euribortracker.domain.model.EuriborTenor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.io.BufferedReader;
import java.io.StringReader;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

@Component
public class EcbResponseParser {

    private static final Logger logger = LoggerFactory.getLogger(EcbResponseParser.class);
    private static final DateTimeFormatter YEAR_MONTH_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM");

    public List<EuriborRate> parseCsvResponse(String csv, EuriborTenor tenor) {
        List<EuriborRate> rates = new ArrayList<>();

        if (csv == null || csv.isBlank()) {
            logger.warn("Empty CSV response for tenor {}", tenor);
            return rates;
        }

        try (BufferedReader reader = new BufferedReader(new StringReader(csv))) {
            String headerLine = reader.readLine();
            if (headerLine == null) {
                logger.warn("No header line in CSV for tenor {}", tenor);
                return rates;
            }

            int timePeriodIndex = findColumnIndex(headerLine, "TIME_PERIOD");
            int obsValueIndex = findColumnIndex(headerLine, "OBS_VALUE");

            if (timePeriodIndex == -1 || obsValueIndex == -1) {
                logger.error("Required columns not found in CSV. Header: {}", headerLine);
                return rates;
            }

            String line;
            while ((line = reader.readLine()) != null) {
                try {
                    EuriborRate rate = parseLine(line, timePeriodIndex, obsValueIndex, tenor);
                    if (rate != null) {
                        rates.add(rate);
                    }
                } catch (Exception e) {
                    logger.debug("Skipping invalid line: {} - {}", line, e.getMessage());
                }
            }
        } catch (Exception e) {
            logger.error("Error parsing CSV response for tenor {}: {}", tenor, e.getMessage());
        }

        logger.info("Parsed {} rates for tenor {}", rates.size(), tenor);
        return rates;
    }

    private int findColumnIndex(String headerLine, String columnName) {
        String[] headers = headerLine.split(",");
        for (int i = 0; i < headers.length; i++) {
            if (headers[i].trim().equalsIgnoreCase(columnName)) {
                return i;
            }
        }
        return -1;
    }

    private EuriborRate parseLine(String line, int timePeriodIndex, int obsValueIndex, EuriborTenor tenor) {
        String[] values = parseCsvLine(line);

        if (values.length <= Math.max(timePeriodIndex, obsValueIndex)) {
            return null;
        }

        String timePeriod = values[timePeriodIndex].trim();
        String obsValue = values[obsValueIndex].trim();

        if (timePeriod.isEmpty() || obsValue.isEmpty()) {
            return null;
        }

        LocalDate date = parseDate(timePeriod);
        if (date == null) {
            return null;
        }

        BigDecimal rate = parseRate(obsValue);
        if (rate == null) {
            return null;
        }

        return new EuriborRate(tenor, rate, date, "ECB");
    }

    private String[] parseCsvLine(String line) {
        List<String> values = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean inQuotes = false;

        for (char c : line.toCharArray()) {
            if (c == '"') {
                inQuotes = !inQuotes;
            } else if (c == ',' && !inQuotes) {
                values.add(current.toString());
                current = new StringBuilder();
            } else {
                current.append(c);
            }
        }
        values.add(current.toString());

        return values.toArray(new String[0]);
    }

    private LocalDate parseDate(String timePeriod) {
        try {
            if (timePeriod.matches("\\d{4}-\\d{2}")) {
                YearMonth yearMonth = YearMonth.parse(timePeriod, YEAR_MONTH_FORMATTER);
                return yearMonth.atEndOfMonth();
            } else if (timePeriod.matches("\\d{4}-\\d{2}-\\d{2}")) {
                return LocalDate.parse(timePeriod);
            }
        } catch (DateTimeParseException e) {
            logger.debug("Could not parse date: {}", timePeriod);
        }
        return null;
    }

    private BigDecimal parseRate(String value) {
        try {
            return new BigDecimal(value.trim());
        } catch (NumberFormatException e) {
            logger.debug("Could not parse rate: {}", value);
            return null;
        }
    }
}

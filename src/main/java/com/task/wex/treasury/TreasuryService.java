package com.task.wex.treasury;

import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
public class TreasuryService {

    private static final String BASE_URL = "https://api.fiscaldata.treasury.gov/services/api/fiscal_service/v1/accounting/od/rates_of_exchange";
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    private final RestTemplate restTemplate;

    public TreasuryService(RestTemplate restTemplate) {
        this.restTemplate = restTemplate;
    }

    public Optional<BigDecimal> getExchangeRate(String country, LocalDate purchaseDate) {
        LocalDate sixMonthsBack = purchaseDate.minusMonths(6);

        String url = BASE_URL
                + "?fields=exchange_rate,record_date,country,currency"
                + "&filter=country:eq:" + country
                + ",record_date:lte:" + purchaseDate.format(DATE_FMT)
                + ",record_date:gte:" + sixMonthsBack.format(DATE_FMT)
                + "&sort=-record_date"
                + "&page%5Bsize%5D=1";

        @SuppressWarnings("unchecked")
        Map<String, Object> response = restTemplate.getForObject(url, Map.class);

        if (response == null) return Optional.empty();

        @SuppressWarnings("unchecked")
        List<Map<String, Object>> data = (List<Map<String, Object>>) response.get("data");

        if (data == null || data.isEmpty()) return Optional.empty();

        String rateStr = (String) data.get(0).get("exchange_rate");
        if (rateStr == null) return Optional.empty();

        return Optional.of(new BigDecimal(rateStr));
    }
}

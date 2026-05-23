package com.task.wex.treasury;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.RestTemplate;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

class TreasuryServiceTest {

    RestTemplate restTemplate;
    TreasuryService service;

    @BeforeEach
    void setUp() {
        restTemplate = mock(RestTemplate.class);
        service = new TreasuryService(restTemplate);
    }

    @Test
    void returnsRateWhenDataPresent() {
        Map<String, Object> entry = Map.of("exchange_rate", "1.35", "record_date", "2024-03-01");
        Map<String, Object> apiResponse = Map.of("data", List.of(entry));

        when(restTemplate.getForObject(anyString(), eq(Map.class))).thenReturn(apiResponse);

        Optional<BigDecimal> rate = service.getExchangeRate("Canada", LocalDate.of(2024, 3, 15));

        assertThat(rate).isPresent();
        assertThat(rate.get()).isEqualByComparingTo("1.35");
    }

    @Test
    void returnsEmptyWhenNoData() {
        Map<String, Object> apiResponse = Map.of("data", List.of());

        when(restTemplate.getForObject(anyString(), eq(Map.class))).thenReturn(apiResponse);

        Optional<BigDecimal> rate = service.getExchangeRate("Canada", LocalDate.of(2024, 3, 15));

        assertThat(rate).isEmpty();
    }

    @Test
    void returnsEmptyWhenResponseIsNull() {
        when(restTemplate.getForObject(anyString(), eq(Map.class))).thenReturn(null);

        Optional<BigDecimal> rate = service.getExchangeRate("Canada", LocalDate.of(2024, 3, 15));

        assertThat(rate).isEmpty();
    }
}

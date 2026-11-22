package com.example.bi.seed;

import com.appjars.dataquery.generator.ValueGenerator;
import java.time.LocalDate;
import java.util.List;
import org.springframework.stereotype.Component;

/**
 * Data Query value generator {@value #KEY}: the first day of the month eleven months ago, so a
 * monthly series up to today has twelve points and only the current month is partial. Used as
 * the default of the "From" parameter of Revenue by month, Top products and Revenue by country
 * and by their dashboard widgets, next to the built-in {@code currentDate} generator for "To".
 */
@Component
public class OneYearAgoValueGenerator implements ValueGenerator {

    public static final String KEY = "oneYearAgo";

    @Override
    public boolean supports(String generatorKey) {
        return KEY.equals(generatorKey);
    }

    @Override
    public Object generateDefaultValue(String generatorKey) {
        return LocalDate.now().withDayOfMonth(1).minusMonths(11);
    }

    @Override
    public List<Object> generateOptions(String generatorKey) {
        return List.of();
    }
}

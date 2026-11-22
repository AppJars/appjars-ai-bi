package com.example.bi.seed;

import com.appjars.dataquery.generator.ValueGenerator;
import java.time.LocalDate;
import java.util.List;
import org.springframework.stereotype.Component;

/**
 * Data Query value generator {@value #KEY}: the date twelve months before today. Used as the
 * default of the "From" parameter of Revenue by month and by its dashboard widget, next to the
 * built-in {@code currentDate} generator for "To".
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
        return LocalDate.now().minusYears(1).plusDays(1);
    }

    @Override
    public List<Object> generateOptions(String generatorKey) {
        return List.of();
    }
}

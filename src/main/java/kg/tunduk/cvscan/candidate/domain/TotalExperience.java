package kg.tunduk.cvscan.candidate.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class TotalExperience {

    private static final Pattern YEARS = Pattern.compile(
            "(\\d+(?:[.,]\\d+)?)\\s*(?:г(?:од(?:а|ов)?)?\\.?|лет)",
            Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE
    );
    private static final Pattern MONTHS = Pattern.compile(
            "(\\d+)\\s*(?:мес(?:яц(?:а|ев)?)?\\.?)",
            Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE
    );
    private static final Pattern NUMBER = Pattern.compile("(\\d+(?:[.,]\\d+)?)");

    private TotalExperience() {
    }

    public static Integer toMonths(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }

        String normalized = value.trim().toLowerCase(Locale.ROOT);
        BigDecimal months = BigDecimal.ZERO;
        boolean matched = false;

        Matcher yearsMatcher = YEARS.matcher(normalized);
        if (yearsMatcher.find()) {
            BigDecimal years = decimal(yearsMatcher.group(1));
            months = months.add(years.multiply(BigDecimal.valueOf(12)));
            matched = true;
        }

        Matcher monthsMatcher = MONTHS.matcher(normalized);
        if (monthsMatcher.find()) {
            months = months.add(new BigDecimal(monthsMatcher.group(1)));
            matched = true;
        }

        if (!matched) {
            Matcher numberMatcher = NUMBER.matcher(normalized);
            if (!numberMatcher.find()) {
                return null;
            }
            months = decimal(numberMatcher.group(1)).multiply(BigDecimal.valueOf(12));
        }

        try {
            return months.setScale(0, RoundingMode.HALF_UP).intValueExact();
        } catch (ArithmeticException exception) {
            return null;
        }
    }

    private static BigDecimal decimal(String value) {
        return new BigDecimal(value.replace(',', '.'));
    }
}

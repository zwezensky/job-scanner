package com.zwezensky.backend.source;

import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Reads annual US dollar pay out of posting text. Anything it can't read confidently comes back empty. */
public final class UsdSalaryParser {

    // "$185,000" or "$185,000 USD". Other currencies don't match, so they're ignored.
    private static final Pattern SINGLE_AMOUNT = Pattern.compile("\\$([\\d,]+)(?:\\.\\d{2})?(?:\\s*USD)?");

    // "$135,000 - $200,000/year", "$150,000–$190,000 USD", "$140,000 to 180,000". The optional
    // last group catches "/month" or "per hour", so those ranges can be rejected.
    private static final Pattern RANGE_IN_TEXT = Pattern.compile(
            "\\$([\\d,]+)(?:\\.\\d{2})?\\s*(?:USD)?\\s*(?:-|–|—|to)\\s*\\$?([\\d,]+)(?:\\.\\d{2})?"
                    + "(?:\\s*USD)?(\\s*(?:/|per\\s+)\\s*(?:hour|hr|week|month|mo)\\b)?",
            Pattern.CASE_INSENSITIVE);

    // Smaller amounts are hourly rates, which can't be compared with an annual pay floor.
    private static final int MIN_ANNUAL_PAY = 10_000;

    private UsdSalaryParser() {
    }

    /** One amount on its own, such as the text of a single pay field. */
    public static Optional<Integer> parseAnnualAmount(String text) {
        Matcher matcher = SINGLE_AMOUNT.matcher(text.strip());
        return matcher.matches() ? annualDollars(matcher.group(1)) : Optional.empty();
    }

    /** The first dollar range in free text, such as a "Salary" paragraph. */
    public static Optional<PayRange> findAnnualRange(String text) {
        Matcher matcher = RANGE_IN_TEXT.matcher(text);
        while (matcher.find()) {
            if (matcher.group(3) != null) {
                continue;
            }
            Optional<Integer> min = annualDollars(matcher.group(1));
            Optional<Integer> max = annualDollars(matcher.group(2));
            if (min.isPresent() && max.isPresent() && min.get() <= max.get()) {
                return Optional.of(new PayRange(min.get(), max.get()));
            }
        }
        return Optional.empty();
    }

    // Commas are dropped, which also handles a trailing one, as in "$200,000, plus equity".
    private static Optional<Integer> annualDollars(String digitsAndCommas) {
        String digits = digitsAndCommas.replace(",", "");
        if (digits.isEmpty() || digits.length() > 9) {
            return Optional.empty();
        }
        int dollars = Integer.parseInt(digits);
        return dollars >= MIN_ANNUAL_PAY ? Optional.of(dollars) : Optional.empty();
    }
}

package com.zwezensky.backend.job;

public final class PayRangeFormatter {

    private PayRangeFormatter() {
    }

    public static String format(Integer payMin, Integer payMax) {
        if (payMin == null && payMax == null) {
            return "Not listed";
        }
        if (payMin == null) {
            return "Up to " + thousands(payMax);
        }
        if (payMax == null) {
            return "From " + thousands(payMin);
        }
        if (payMin.equals(payMax)) {
            return thousands(payMin);
        }
        return thousands(payMin) + "–" + thousands(payMax);
    }

    private static String thousands(int dollars) {
        return "$" + Math.round(dollars / 1000.0) + "k";
    }
}

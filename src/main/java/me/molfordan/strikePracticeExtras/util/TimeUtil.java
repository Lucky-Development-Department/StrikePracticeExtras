package me.molfordan.strikePracticeExtras.util;

public class TimeUtil {

    public static long parseDuration(String input) {
        if (input == null || input.isEmpty()) return -1;

        input = input.toLowerCase().trim();
        long multiplier;

        if (input.endsWith("s")) {
            multiplier = 1000L;
            input = input.substring(0, input.length() - 1);
        } else if (input.endsWith("min") || input.endsWith("m")) {
            multiplier = 60_000L;
            input = input.replace("min", "").replace("m", "");
        } else if (input.endsWith("h")) {
            multiplier = 3_600_000L;
            input = input.substring(0, input.length() - 1);
        } else if (input.endsWith("d")) {
            multiplier = 86_400_000L;
            input = input.substring(0, input.length() - 1);
        } else if (input.endsWith("w")) {
            multiplier = 7L * 86_400_000L;
            input = input.substring(0, input.length() - 1);
        } else if (input.endsWith("y")) {
            multiplier = 365L * 86_400_000L;
            input = input.substring(0, input.length() - 1);
        } else {
            // fallback: treat as seconds
            multiplier = 1000L;
        }

        try {
            long value = Long.parseLong(input.trim());
            return value * multiplier;
        } catch (NumberFormatException e) {
            return -1; // invalid format
        }
    }

    public static String formatDuration(long ms) {
        if (ms <= 0) return "Permanent";

        long seconds = ms / 1000;
        long years = seconds / (365 * 24 * 60 * 60);
        seconds %= 365 * 24 * 60 * 60;
        long weeks = seconds / (7 * 24 * 60 * 60);
        seconds %= 7 * 24 * 60 * 60;
        long days = seconds / (24 * 60 * 60);
        seconds %= 24 * 60 * 60;
        long hours = seconds / 3600;
        seconds %= 3600;
        long minutes = seconds / 60;
        seconds %= 60;

        StringBuilder sb = new StringBuilder();
        if (years > 0) sb.append(years).append(" year").append(years > 1 ? "s " : " ");
        if (weeks > 0) sb.append(weeks).append(" week").append(weeks > 1 ? "s " : " ");
        if (days > 0) sb.append(days).append(" day").append(days > 1 ? "s " : " ");
        if (hours > 0) sb.append(hours).append(" hour").append(hours > 1 ? "s " : " ");
        if (minutes > 0) sb.append(minutes).append(" minute").append(minutes > 1 ? "s " : " ");
        if (seconds > 0) sb.append(seconds).append(" second").append(seconds > 1 ? "s " : " ");

        String result = sb.toString().trim();
        return result.isEmpty() ? "0 seconds" : result;
    }
}

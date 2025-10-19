package com.example.todo.util;

import java.time.*;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeFormatterBuilder;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoField;
import java.time.temporal.TemporalAccessor;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class DateTimeUtil {
    private DateTimeUtil() {}

    private static final DateTimeFormatter[] SUPPORTED_FORMATTERS = new DateTimeFormatter[] {
            DateTimeFormatter.ISO_INSTANT,
            DateTimeFormatter.ISO_OFFSET_DATE_TIME,
            DateTimeFormatter.ISO_LOCAL_DATE_TIME,
            new DateTimeFormatterBuilder()
                    .parseCaseInsensitive()
                    .appendPattern("yyyy-MM-dd HH:mm[:ss]")
                    .toFormatter(Locale.getDefault()),
            new DateTimeFormatterBuilder()
                    .parseCaseInsensitive()
                    .appendPattern("yyyy-MM-dd")
                    .toFormatter(Locale.getDefault())
    };

    public static long parseToEpochMillis(String input) {
        if (input == null || input.isBlank()) {
            throw new IllegalArgumentException("Date/time string cannot be blank");
        }
        String trimmed = input.trim();

        // Try duration shorthand like 15m, 2h, 1d from now
        Long durationMs = tryParseDurationToMillis(trimmed);
        if (durationMs != null) {
            return System.currentTimeMillis() + durationMs;
        }

        for (DateTimeFormatter formatter : SUPPORTED_FORMATTERS) {
            try {
                TemporalAccessor parsed = formatter.parse(trimmed);
                if (parsed.isSupported(ChronoField.INSTANT_SECONDS)) {
                    Instant instant = Instant.from(parsed);
                    return instant.toEpochMilli();
                }
                // interpret as local date/time in system zone
                if (parsed.isSupported(ChronoField.HOUR_OF_DAY)) {
                    LocalDateTime ldt = LocalDateTime.from(parsed);
                    return ldt.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli();
                } else {
                    LocalDate ld = LocalDate.from(parsed);
                    return ld.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli();
                }
            } catch (DateTimeParseException ignored) {
            }
        }
        // Last attempt: allow space instead of T in ISO
        try {
            String isoLike = trimmed.replace(' ', 'T');
            Instant instant = Instant.parse(isoLike.endsWith("Z") || isoLike.contains("+") ? isoLike : isoLike + "Z");
            return instant.toEpochMilli();
        } catch (Exception ignored) {
        }
        throw new IllegalArgumentException("Unrecognized date/time format: '" + input + "'");
    }

    private static final Pattern DURATION_PATTERN = Pattern.compile("^(\\d+)([smhdw])$", Pattern.CASE_INSENSITIVE);

    public static Long tryParseDurationToMillis(String input) {
        Matcher m = DURATION_PATTERN.matcher(input.trim());
        if (!m.matches()) return null;
        long value = Long.parseLong(m.group(1));
        char unit = Character.toLowerCase(m.group(2).charAt(0));
        return switch (unit) {
            case 's' -> Duration.ofSeconds(value).toMillis();
            case 'm' -> Duration.ofMinutes(value).toMillis();
            case 'h' -> Duration.ofHours(value).toMillis();
            case 'd' -> Duration.ofDays(value).toMillis();
            case 'w' -> Duration.ofDays(value * 7).toMillis();
            default -> null;
        };
    }

    public static String formatEpochMillis(long epochMs) {
        ZonedDateTime zdt = Instant.ofEpochMilli(epochMs).atZone(ZoneId.systemDefault());
        return zdt.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"));
    }

    public static String formatRelativeFromNow(long epochMs) {
        long now = System.currentTimeMillis();
        long diffMs = epochMs - now;
        boolean past = diffMs < 0;
        long abs = Math.abs(diffMs);
        long days = abs / (24 * 3600_000L);
        long hours = (abs % (24 * 3600_000L)) / 3600_000L;
        long minutes = (abs % 3600_000L) / 60_000L;
        String core;
        if (days > 0) core = days + "d " + hours + "h";
        else if (hours > 0) core = hours + "h " + minutes + "m";
        else core = minutes + "m";
        return past ? core + " ago" : "in " + core;
    }
}

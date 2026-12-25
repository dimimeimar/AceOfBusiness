package com.project.aceofbusiness.utils;

import android.content.Context;

import com.project.aceofbusiness.R;

import java.text.SimpleDateFormat;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeFormatterBuilder;
import java.time.temporal.TemporalAccessor;
import java.util.Date;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

public final class DateUtils {
    private static final DateTimeFormatter TIMESTAMP = new DateTimeFormatterBuilder()
            .append(DateTimeFormatter.ISO_LOCAL_DATE_TIME)
            .appendPattern("[XXX][XX][X]")
            .toFormatter(Locale.US);

    private DateUtils() {
    }

    private static OffsetDateTime parse(String value) {
        if (value == null || value.isEmpty()) return null;
        try {
            if (value.length() == 10) {
                return LocalDate.parse(value).atStartOfDay().atOffset(ZoneOffset.UTC);
            }
            TemporalAccessor parsed = TIMESTAMP.parseBest(value.trim().replace(' ', 'T'),
                    OffsetDateTime::from, LocalDateTime::from);
            if (parsed instanceof OffsetDateTime) return (OffsetDateTime) parsed;
            return ((LocalDateTime) parsed).atOffset(ZoneOffset.UTC);
        } catch (Exception e) {
            return null;
        }
    }

    public static Date parseTimestamp(String value) {
        OffsetDateTime parsed = parse(value);
        return parsed != null ? Date.from(parsed.toInstant()) : null;
    }

    public static Date parseDay(String value) {
        OffsetDateTime parsed = parse(value);
        if (parsed == null) return null;
        LocalDate day = parsed.withOffsetSameInstant(ZoneOffset.UTC).toLocalDate();
        return Date.from(day.atTime(12, 0).atZone(ZoneId.systemDefault()).toInstant());
    }

    public static String toWireDay(Date date) {
        LocalDate day = Instant.ofEpochMilli(date.getTime()).atZone(ZoneId.systemDefault()).toLocalDate();
        return day + "T12:00:00Z";
    }

    public static String formatDay(Date date) {
        return new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(date);
    }

    public static String timeAgo(Context context, Date date) {
        if (date == null) return "";
        long diff = System.currentTimeMillis() - date.getTime();
        if (diff < TimeUnit.MINUTES.toMillis(1)) return context.getString(R.string.just_now);
        if (diff < TimeUnit.HOURS.toMillis(1)) return TimeUnit.MILLISECONDS.toMinutes(diff) + context.getString(R.string.time_minutes);
        if (diff < TimeUnit.DAYS.toMillis(1)) return TimeUnit.MILLISECONDS.toHours(diff) + context.getString(R.string.time_hours);
        if (diff < TimeUnit.DAYS.toMillis(7)) return TimeUnit.MILLISECONDS.toDays(diff) + context.getString(R.string.time_days);
        return new SimpleDateFormat("dd MMM", Locale.getDefault()).format(date);
    }
}

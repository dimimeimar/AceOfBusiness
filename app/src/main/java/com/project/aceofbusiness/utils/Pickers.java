package com.project.aceofbusiness.utils;

import androidx.fragment.app.FragmentManager;

import com.google.android.material.datepicker.CalendarConstraints;
import com.google.android.material.datepicker.DateValidatorPointForward;
import com.google.android.material.datepicker.MaterialDatePicker;
import com.google.android.material.timepicker.MaterialTimePicker;
import com.google.android.material.timepicker.TimeFormat;
import com.project.aceofbusiness.R;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.Date;
import java.util.Locale;
import java.util.function.Consumer;

public final class Pickers {

    private Pickers() {
    }

    public static void pickDay(FragmentManager fragmentManager, Consumer<Date> onPicked) {
        long today = LocalDate.now().atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli();
        MaterialDatePicker<Long> picker = MaterialDatePicker.Builder.datePicker()
                .setTitleText(R.string.select_date)
                .setSelection(today)
                .setCalendarConstraints(new CalendarConstraints.Builder()
                        .setStart(today)
                        .setValidator(DateValidatorPointForward.from(today))
                        .build())
                .build();
        picker.addOnPositiveButtonClickListener(millis -> {
            LocalDate day = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate();
            onPicked.accept(Date.from(day.atTime(12, 0).atZone(ZoneId.systemDefault()).toInstant()));
        });
        picker.show(fragmentManager, "day_picker");
    }

    public static void pickTime(FragmentManager fragmentManager, Consumer<String> onPicked) {
        MaterialTimePicker picker = new MaterialTimePicker.Builder()
                .setTimeFormat(TimeFormat.CLOCK_24H)
                .setHour(LocalTime.now().plusHours(1).getHour())
                .setMinute(0)
                .setTitleText(R.string.select_time)
                .build();
        picker.addOnPositiveButtonClickListener(v -> onPicked.accept(
                String.format(Locale.US, "%02d:%02d", picker.getHour(), picker.getMinute())));
        picker.show(fragmentManager, "time_picker");
    }
}

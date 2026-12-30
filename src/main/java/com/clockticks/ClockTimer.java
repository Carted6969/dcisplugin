package com.clockticks;

import java.time.ZonedDateTime;
import java.util.Locale;

public record ClockTimer(
        String name,
        ScheduleType scheduleType,
        int hour24,      // 0-23 (unused for DEFAULT_12_AM_PM and CUSTOM_HOURLY)
        int minute,      // 0-59 (0 for DEFAULT_12_AM_PM)
        String command
) {

    public enum ScheduleType {
        DEFAULT_12_AM_PM,
        CUSTOM_DAILY,
        CUSTOM_TWICE_DAILY,
        CUSTOM_HOURLY,
        CUSTOM_ONCE
    }

    public String key() {
        return name.toLowerCase(Locale.ROOT);
    }

    public boolean matches(ZonedDateTime istNow) {
        int currentHour = istNow.getHour();
        int currentMinute = istNow.getMinute();

        return switch (scheduleType) {
            case DEFAULT_12_AM_PM ->
                    (currentHour == 0 || currentHour == 12) && currentMinute == 0;
            case CUSTOM_DAILY, CUSTOM_ONCE ->
                    currentHour == hour24 && currentMinute == minute;
            case CUSTOM_TWICE_DAILY ->
                    (currentHour % 12) == (hour24 % 12) && currentMinute == minute;
            case CUSTOM_HOURLY ->
                    currentMinute == minute;
        };
    }

    public String describeSchedule() {
        return switch (scheduleType) {
            case DEFAULT_12_AM_PM -> "Default (12:00 AM & 12:00 PM IST)";
            case CUSTOM_DAILY -> "Custom Daily at " + formatTime12(hour24, minute) + " IST";
            case CUSTOM_TWICE_DAILY -> "Custom Twice Daily at "
                    + formatTime12(hour24 % 12, minute) + " & "
                    + formatTime12((hour24 % 12) + 12, minute) + " IST";
            case CUSTOM_HOURLY -> String.format("Custom Hourly at :%02d IST", minute);
            case CUSTOM_ONCE -> "Custom Once at " + formatTime12(hour24, minute) + " IST";
        };
    }

    public static String formatTime12(int hour24, int minute) {
        String meridiem = hour24 >= 12 ? "PM" : "AM";
        int hour12 = hour24 % 12;
        if (hour12 == 0) {
            hour12 = 12;
        }
        return String.format("%02d:%02d %s", hour12, minute, meridiem);
    }
}

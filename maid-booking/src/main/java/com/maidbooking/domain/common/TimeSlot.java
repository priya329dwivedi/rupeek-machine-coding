package com.maidbooking.domain.common;

import java.time.LocalDate;
import java.time.LocalTime;

/**
 * A block of whole hours on one day, e.g. 2027-01-11 09:00-11:00.
 * End is exclusive, so 09:00-11:00 and 11:00-12:00 do not overlap.
 */
public record TimeSlot(LocalDate date, LocalTime start, LocalTime end) {

    public TimeSlot {
        if (date == null || start == null || end == null) {
            throw new ValidationException("date, start and end are required");
        }
        if (!isWholeHour(start) || !isWholeHour(end)) {
            throw new ValidationException("slots must start and end on the hour");
        }
        if (!end.isAfter(start)) {
            throw new ValidationException("end must be after start");
        }
    }

    /** e.g. of(date, 09:00, 2) = 09:00-11:00. Slots must end by 23:00 (no overnight work). */
    public static TimeSlot of(LocalDate date, LocalTime start, int hours) {
        if (hours <= 0 || start.getHour() + hours > 23) {
            throw new ValidationException("slot must be at least 1 hour and end by 23:00");
        }
        return new TimeSlot(date, start, start.plusHours(hours));
    }

    public int hours() {
        return end.getHour() - start.getHour();
    }

    public boolean overlaps(TimeSlot other) {
        return date.equals(other.date) && start.isBefore(other.end) && other.start.isBefore(end);
    }

    private static boolean isWholeHour(LocalTime time) {
        return time.getMinute() == 0 && time.getSecond() == 0 && time.getNano() == 0;
    }
}

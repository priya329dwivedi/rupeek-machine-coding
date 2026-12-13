package com.maidbooking.domain.maid;

import com.maidbooking.domain.common.TimeSlot;
import com.maidbooking.domain.common.ValidationException;

import java.time.DayOfWeek;
import java.time.LocalTime;

/** A weekly working window, e.g. MONDAY 08:00-14:00. */
public record AvailabilityWindow(DayOfWeek day, LocalTime start, LocalTime end) {

    public AvailabilityWindow {
        if (day == null || start == null || end == null || !end.isAfter(start)) {
            throw new ValidationException("availability window needs a day and start before end");
        }
    }

    /** True if the slot falls on this weekday and fits completely inside the window. */
    public boolean covers(TimeSlot slot) {
        return slot.date().getDayOfWeek() == day
                && !slot.start().isBefore(start)
                && !slot.end().isAfter(end);
    }
}

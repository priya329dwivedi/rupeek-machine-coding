package com.maidbooking.domain;

import com.maidbooking.domain.common.TimeSlot;
import com.maidbooking.domain.common.ValidationException;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TimeSlotTest {

    private static final LocalDate MONDAY = LocalDate.of(2027, 1, 11);

    private static TimeSlot slot(int startHour, int hours) {
        return TimeSlot.of(MONDAY, LocalTime.of(startHour, 0), hours);
    }

    @Test
    void buildsSlotFromStartAndHours() {
        TimeSlot slot = slot(9, 2);
        assertThat(slot.end()).isEqualTo(LocalTime.of(11, 0));
        assertThat(slot.hours()).isEqualTo(2);
    }

    @Test
    void rejectsNonWholeHoursAndBadRanges() {
        assertThatThrownBy(() -> new TimeSlot(MONDAY, LocalTime.of(9, 30), LocalTime.of(11, 0)))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> slot(9, 0)).isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> slot(22, 2)).isInstanceOf(ValidationException.class);   // past 23:00
    }

    @Test
    void detectsOverlapOnlyOnSameDay() {
        assertThat(slot(9, 2).overlaps(slot(10, 2))).isTrue();
        assertThat(slot(9, 2).overlaps(slot(11, 1))).isFalse();   // back to back
        assertThat(slot(9, 2).overlaps(TimeSlot.of(MONDAY.plusDays(1), LocalTime.of(9, 0), 2))).isFalse();
    }
}

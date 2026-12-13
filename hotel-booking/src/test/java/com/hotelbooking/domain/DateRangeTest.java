package com.hotelbooking.domain;

import com.hotelbooking.domain.common.DateRange;
import com.hotelbooking.domain.common.ValidationException;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class DateRangeTest {

    private static DateRange range(int fromDay, int toDay) {
        return new DateRange(LocalDate.of(2026, 1, fromDay), LocalDate.of(2026, 1, toDay));
    }

    @Test
    void countsNightsExcludingCheckOutDay() {
        assertThat(range(10, 13).nights()).isEqualTo(3);
        assertThat(range(10, 13).eachNight())
                .containsExactly(LocalDate.of(2026, 1, 10), LocalDate.of(2026, 1, 11), LocalDate.of(2026, 1, 12));
    }

    @Test
    void rejectsCheckOutNotAfterCheckIn() {
        assertThatThrownBy(() -> range(10, 10)).isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> range(12, 10)).isInstanceOf(ValidationException.class);
    }
}

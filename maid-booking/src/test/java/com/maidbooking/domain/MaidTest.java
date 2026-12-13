package com.maidbooking.domain;

import com.maidbooking.domain.common.Money;
import com.maidbooking.domain.common.TimeSlot;
import com.maidbooking.domain.common.ValidationException;
import com.maidbooking.domain.maid.AvailabilityWindow;
import com.maidbooking.domain.maid.Gender;
import com.maidbooking.domain.maid.Maid;
import com.maidbooking.domain.maid.ServiceType;
import org.junit.jupiter.api.Test;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class MaidTest {

    private static final LocalDate MONDAY = LocalDate.of(2027, 1, 11);
    private static final AvailabilityWindow MON_8_TO_14 =
            new AvailabilityWindow(DayOfWeek.MONDAY, LocalTime.of(8, 0), LocalTime.of(14, 0));

    private final Maid maid = new Maid("Sunita", "Indiranagar", Gender.FEMALE, 4.5,
            Set.of(ServiceType.CLEANING), Money.of(200), List.of(MON_8_TO_14));

    @Test
    void worksOnlyInsideHerWindows() {
        assertThat(maid.worksDuring(TimeSlot.of(MONDAY, LocalTime.of(8, 0), 6))).isTrue();
        assertThat(maid.worksDuring(TimeSlot.of(MONDAY, LocalTime.of(13, 0), 2))).isFalse();   // runs past 14:00
        assertThat(maid.worksDuring(TimeSlot.of(MONDAY.plusDays(1), LocalTime.of(9, 0), 1))).isFalse(); // Tuesday
    }

    @Test
    void validatesProfile() {
        assertThatThrownBy(() -> new Maid("X", "Y", Gender.MALE, 6, Set.of(ServiceType.COOKING), Money.of(100), List.of(MON_8_TO_14)))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> new Maid("X", "Y", Gender.MALE, 4, Set.of(), Money.of(100), List.of(MON_8_TO_14)))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> new Maid("X", "Y", Gender.MALE, 4, Set.of(ServiceType.COOKING), Money.of(100), List.of()))
                .isInstanceOf(ValidationException.class);
    }
}

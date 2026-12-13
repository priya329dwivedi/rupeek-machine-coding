package com.maidbooking.domain;

import com.maidbooking.domain.booking.Occurrence;
import com.maidbooking.domain.booking.OccurrenceStatus;
import com.maidbooking.domain.common.InvalidStateTransitionException;
import com.maidbooking.domain.common.Money;
import com.maidbooking.domain.common.TimeSlot;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class OccurrenceTest {

    private Occurrence occurrence;

    @BeforeEach
    void setUp() {
        occurrence = new Occurrence(TimeSlot.of(LocalDate.of(2027, 1, 11), LocalTime.of(9, 0), 2), Money.of(400));
    }

    @Test
    void pendingAndConfirmedBlockTheSlot() {
        assertThat(occurrence.blocksSlot()).isTrue();
        occurrence.confirm();
        assertThat(occurrence.blocksSlot()).isTrue();
        occurrence.cancel();
        assertThat(occurrence.blocksSlot()).isFalse();
        assertThat(occurrence.getStatus()).isEqualTo(OccurrenceStatus.CANCELLED);
    }

    @Test
    void failedPaymentFreesSlotAndIsTerminal() {
        occurrence.markPaymentFailed();
        assertThat(occurrence.blocksSlot()).isFalse();
        assertThatThrownBy(occurrence::confirm).isInstanceOf(InvalidStateTransitionException.class);
    }

    @Test
    void cannotCancelTwice() {
        occurrence.cancel();
        assertThatThrownBy(occurrence::cancel).isInstanceOf(InvalidStateTransitionException.class);
    }
}

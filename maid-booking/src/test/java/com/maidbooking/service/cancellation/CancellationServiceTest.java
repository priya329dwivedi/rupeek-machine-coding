package com.maidbooking.service.cancellation;

import com.maidbooking.domain.booking.Booking;
import com.maidbooking.domain.booking.BookingType;
import com.maidbooking.domain.booking.Occurrence;
import com.maidbooking.domain.booking.OccurrenceStatus;
import com.maidbooking.domain.common.InvalidStateTransitionException;
import com.maidbooking.domain.common.Money;
import com.maidbooking.domain.common.ValidationException;
import com.maidbooking.domain.maid.Maid;
import com.maidbooking.domain.maid.ServiceType;
import com.maidbooking.domain.payment.Payment;
import com.maidbooking.domain.payment.PaymentMethod;
import com.maidbooking.service.booking.BookingRequest;
import com.maidbooking.support.TestFixtures;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalTime;
import java.time.ZoneOffset;
import java.util.Set;

import static com.maidbooking.support.TestFixtures.MONDAY;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Now = Mon 11th 09:20. Series: Mon + Wed 11:00 2h from Mon 11th to Sun 24th -> 11th, 13th, 18th, 20th. */
class CancellationServiceTest {

    private static final String CARD = "4111111111111111";

    private TestFixtures fx;
    private CancellationService cancellationService;
    private Maid maid;
    private Booking series;

    @BeforeEach
    void setUp() {
        fx = new TestFixtures();
        cancellationService = fx.cancellationService;
        maid = fx.addMaid(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY);
        series = fx.bookingService.createBooking(new BookingRequest(BookingType.RECURRING, "c1", maid.getId(),
                ServiceType.CLEANING, 2, null, LocalTime.of(11, 0),
                Set.of(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY), MONDAY, MONDAY.plusDays(13)));
    }

    private Occurrence visit(int index) {
        return series.getOccurrences().stream()
                .sorted((a, b) -> a.getSlot().date().compareTo(b.getSlot().date()))
                .toList().get(index);
    }

    private Payment pay(Occurrence visit) {
        return fx.paymentService.pay(series.getId(), visit.getId(), PaymentMethod.CARD, CARD, null);
    }

    @Test
    void cancellingOnePaidVisitRefundsItFreesTheSlotAndLeavesOthersAlone() {
        Occurrence wed13 = visit(1);
        Payment payment = pay(wed13);

        CancellationResult result = cancellationService.cancelVisit(series.getId(), wed13.getId());

        assertThat(result.totalRefund()).isEqualTo(Money.of(400));         // > 24h ahead: full refund
        assertThat(payment.getRefundedAmount()).isEqualTo(Money.of(400));
        assertThat(wed13.getStatus()).isEqualTo(OccurrenceStatus.CANCELLED);
        assertThat(fx.scheduleService.isFree(maid, wed13.getSlot())).isTrue();
        assertThat(visit(0).getStatus()).isEqualTo(OccurrenceStatus.PENDING_PAYMENT);
        assertThat(visit(2).getStatus()).isEqualTo(OccurrenceStatus.PENDING_PAYMENT);
    }

    @Test
    void cancellingPaidVisitSoonGivesPartialRefund() {
        Occurrence mon11 = visit(0);   // starts 11:00 today, now 09:20 -> 1h40m before -> no refund
        pay(mon11);

        assertThat(cancellationService.cancelVisit(series.getId(), mon11.getId()).totalRefund())
                .isEqualTo(Money.ZERO);
    }

    @Test
    void cancellingUnpaidVisitRefundsNothing() {
        CancellationResult result = cancellationService.cancelVisit(series.getId(), visit(2).getId());

        assertThat(result.totalRefund()).isEqualTo(Money.ZERO);
        assertThat(visit(2).getStatus()).isEqualTo(OccurrenceStatus.CANCELLED);
    }

    @Test
    void cancellingWholeSeriesCancelsOnlyUpcomingActiveVisitsAndRefundsPaidOnes() {
        pay(visit(1));                                   // Wed 13th paid
        fx.paymentService.pay(series.getId(), visit(2).getId(), PaymentMethod.CARD, "4000000000000002", null);  // 18th failed

        // It is now Mon 11th 12:00: the first visit (11:00) has started
        Clock noon = Clock.fixed(MONDAY.atTime(12, 0).toInstant(ZoneOffset.UTC), ZoneOffset.UTC);
        CancellationResult result = fx.cancellationServiceAt(noon, new StandardCancellationPolicy())
                .cancelBooking(series.getId());

        assertThat(result.cancelledVisits()).extracting(CancellationResult.CancelledVisit::occurrenceId)
                .containsExactlyInAnyOrder(visit(1).getId(), visit(3).getId());
        assertThat(result.totalRefund()).isEqualTo(Money.of(400));   // only the paid 13th
        assertThat(visit(0).getStatus()).isEqualTo(OccurrenceStatus.PENDING_PAYMENT);   // started: untouched
        assertThat(visit(2).getStatus()).isEqualTo(OccurrenceStatus.PAYMENT_FAILED);    // already inactive
    }

    @Test
    void cannotCancelTheSameVisitTwice() {
        cancellationService.cancelVisit(series.getId(), visit(1).getId());

        assertThatThrownBy(() -> cancellationService.cancelVisit(series.getId(), visit(1).getId()))
                .isInstanceOf(InvalidStateTransitionException.class);
    }

    @Test
    void cannotCancelAVisitThatHasStarted() {
        Clock duringFirstVisit = Clock.fixed(MONDAY.atTime(11, 30).toInstant(ZoneOffset.UTC), ZoneOffset.UTC);

        assertThatThrownBy(() -> fx.cancellationServiceAt(duringFirstVisit, new StandardCancellationPolicy())
                .cancelVisit(series.getId(), visit(0).getId()))
                .isInstanceOf(ValidationException.class);
    }

    @Test
    void cancellingABookingWithNothingLeftIs409() {
        cancellationService.cancelBooking(series.getId());

        assertThatThrownBy(() -> cancellationService.cancelBooking(series.getId()))
                .isInstanceOf(InvalidStateTransitionException.class);
    }

    @Test
    void cancelledVisitCannotBePaid() {
        cancellationService.cancelVisit(series.getId(), visit(1).getId());

        assertThatThrownBy(() -> pay(visit(1))).isInstanceOf(InvalidStateTransitionException.class);
    }
}

package com.maidbooking.service.payment;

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
import com.maidbooking.domain.payment.PaymentStatus;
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

class PaymentServiceTest {

    private static final String CARD = "4111111111111111";
    private static final String DECLINED_CARD = "4000000000000002";

    private TestFixtures fx;
    private PaymentService paymentService;
    private Maid maid;
    private Booking series;          // Mon + Wed 11:00 2h, Mon 11th .. Sun 17th -> 2 visits
    private Occurrence firstVisit;
    private Occurrence secondVisit;

    @BeforeEach
    void setUp() {
        fx = new TestFixtures();
        paymentService = fx.paymentService;
        maid = fx.addMaid(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY);
        series = fx.bookingService.createBooking(new BookingRequest(BookingType.RECURRING, "c1", maid.getId(),
                ServiceType.CLEANING, 2, null, LocalTime.of(11, 0),
                Set.of(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY), MONDAY, MONDAY.plusDays(6)));
        firstVisit = series.getOccurrences().get(0);
        secondVisit = series.getOccurrences().get(1);
    }

    private Payment pay(Occurrence visit, String card) {
        return paymentService.pay(series.getId(), visit.getId(), PaymentMethod.CARD, card, null);
    }

    @Test
    void payingOneVisitConfirmsOnlyThatVisit() {
        Payment payment = pay(firstVisit, CARD);

        assertThat(payment.getStatus()).isEqualTo(PaymentStatus.SUCCESS);
        assertThat(payment.getAmount()).isEqualTo(Money.of(400));   // 2h x 200, one visit only
        assertThat(firstVisit.getStatus()).isEqualTo(OccurrenceStatus.CONFIRMED);
        assertThat(secondVisit.getStatus()).isEqualTo(OccurrenceStatus.PENDING_PAYMENT);
    }

    @Test
    void declinedPaymentFailsTheVisitAndFreesTheMaidsSlot() {
        Payment payment = pay(firstVisit, DECLINED_CARD);

        assertThat(payment.getStatus()).isEqualTo(PaymentStatus.FAILED);
        assertThat(firstVisit.getStatus()).isEqualTo(OccurrenceStatus.PAYMENT_FAILED);
        assertThat(fx.scheduleService.isFree(maid, firstVisit.getSlot())).isTrue();
        assertThat(fx.scheduleService.isFree(maid, secondVisit.getSlot())).isFalse();   // other visit unaffected
    }

    @Test
    void invalidDetailsLeaveVisitPendingForRetry() {
        assertThatThrownBy(() -> pay(firstVisit, "1234")).isInstanceOf(ValidationException.class);

        assertThat(firstVisit.getStatus()).isEqualTo(OccurrenceStatus.PENDING_PAYMENT);
        assertThat(fx.paymentRepository.findByOccurrenceId(firstVisit.getId())).isEmpty();
    }

    @Test
    void cannotPayTheSameVisitTwice() {
        pay(firstVisit, CARD);

        assertThatThrownBy(() -> pay(firstVisit, CARD)).isInstanceOf(InvalidStateTransitionException.class);
        assertThat(fx.paymentRepository.findByOccurrenceId(firstVisit.getId())).hasSize(1);
    }

    @Test
    void cannotPayForAVisitThatHasAlreadyStarted() {
        Clock duringFirstVisit = Clock.fixed(MONDAY.atTime(11, 30).toInstant(ZoneOffset.UTC), ZoneOffset.UTC);

        assertThatThrownBy(() -> fx.paymentServiceAt(duringFirstVisit)
                .pay(series.getId(), firstVisit.getId(), PaymentMethod.UPI, "c1@okbank", null))
                .isInstanceOf(ValidationException.class);
    }

    @Test
    void unknownVisitIsNotFound() {
        assertThatThrownBy(() -> paymentService.pay(series.getId(), "nope", PaymentMethod.CARD, CARD, null))
                .hasMessageContaining("not found");
    }

    @Test
    void sameIdempotencyKeyReturnsOriginalPaymentWithoutChargingAgain() {
        Payment first = paymentService.pay(series.getId(), firstVisit.getId(), PaymentMethod.CARD, CARD, "key-1");
        Payment retry = paymentService.pay(series.getId(), firstVisit.getId(), PaymentMethod.CARD, CARD, "key-1");

        assertThat(retry).isSameAs(first);
        assertThat(fx.paymentRepository.findByOccurrenceId(firstVisit.getId())).hasSize(1);
    }

    @Test
    void retryOfDeclinedPaymentReturnsTheSameFailure() {
        Payment first = paymentService.pay(series.getId(), firstVisit.getId(), PaymentMethod.CARD, DECLINED_CARD, "key-2");
        Payment retry = paymentService.pay(series.getId(), firstVisit.getId(), PaymentMethod.CARD, DECLINED_CARD, "key-2");

        assertThat(retry).isSameAs(first);
        assertThat(retry.getStatus()).isEqualTo(PaymentStatus.FAILED);
    }

    @Test
    void sameKeyForAnotherVisitIsRejected() {
        paymentService.pay(series.getId(), firstVisit.getId(), PaymentMethod.CARD, CARD, "key-3");

        assertThatThrownBy(() -> paymentService.pay(series.getId(), secondVisit.getId(), PaymentMethod.CARD, CARD, "key-3"))
                .isInstanceOf(ValidationException.class);
    }
}

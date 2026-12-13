package com.maidbooking.support;

import com.maidbooking.domain.common.Money;
import com.maidbooking.domain.maid.AvailabilityWindow;
import com.maidbooking.domain.maid.Gender;
import com.maidbooking.domain.maid.Maid;
import com.maidbooking.domain.maid.ServiceType;
import com.maidbooking.repository.inmemory.InMemoryBookingRepository;
import com.maidbooking.repository.inmemory.InMemoryMaidRepository;
import com.maidbooking.repository.inmemory.InMemoryPaymentRepository;
import com.maidbooking.service.MaidService;
import com.maidbooking.service.ScheduleService;
import com.maidbooking.service.booking.BookingService;
import com.maidbooking.service.booking.InstantBookingStrategy;
import com.maidbooking.service.booking.RecurringBookingStrategy;
import com.maidbooking.service.booking.ScheduledBookingStrategy;
import com.maidbooking.service.cancellation.CancellationPolicy;
import com.maidbooking.service.cancellation.CancellationService;
import com.maidbooking.service.cancellation.StandardCancellationPolicy;
import com.maidbooking.service.payment.CardPaymentProcessor;
import com.maidbooking.service.payment.MockPaymentGateway;
import com.maidbooking.service.payment.PaymentService;
import com.maidbooking.service.payment.UpiPaymentProcessor;
import com.maidbooking.service.payment.WalletPaymentProcessor;
import com.maidbooking.service.pricing.FlatPricingStrategy;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneOffset;
import java.util.Arrays;
import java.util.List;
import java.util.Set;

/** Shared wiring for service tests: real in-memory repositories and a fixed clock. */
public class TestFixtures {

    /** "Now" in tests: Monday 2027-01-11 at 09:20. */
    public static final LocalDate MONDAY = LocalDate.of(2027, 1, 11);
    public static final Clock CLOCK = Clock.fixed(MONDAY.atTime(9, 20).toInstant(ZoneOffset.UTC), ZoneOffset.UTC);

    public final InMemoryMaidRepository maidRepository = new InMemoryMaidRepository();
    public final InMemoryBookingRepository bookingRepository = new InMemoryBookingRepository();
    public final MaidService maidService = new MaidService(maidRepository);
    public final ScheduleService scheduleService = new ScheduleService(bookingRepository);
    public final BookingService bookingService = new BookingService(maidService, scheduleService, bookingRepository,
            List.of(new InstantBookingStrategy(), new ScheduledBookingStrategy(), new RecurringBookingStrategy()),
            new FlatPricingStrategy(), CLOCK);
    public final InMemoryPaymentRepository paymentRepository = new InMemoryPaymentRepository();
    public final MockPaymentGateway gateway = new MockPaymentGateway();
    public final PaymentService paymentService = paymentServiceAt(CLOCK);

    public final CancellationService cancellationService = cancellationServiceAt(CLOCK, new StandardCancellationPolicy());

    public CancellationService cancellationServiceAt(Clock clock, CancellationPolicy policy) {
        return new CancellationService(bookingService, paymentRepository, gateway, policy, clock);
    }

    /** A PaymentService that sees a different "now" (e.g. after a visit has started). */
    public PaymentService paymentServiceAt(Clock clock) {
        return new PaymentService(bookingService, paymentRepository, List.of(new CardPaymentProcessor(gateway),
                new UpiPaymentProcessor(gateway), new WalletPaymentProcessor(gateway)), clock);
    }

    /** Cleaner, 200/hour, working 08:00-14:00 on the given days. */
    public Maid addMaid(DayOfWeek... days) {
        List<AvailabilityWindow> windows = Arrays.stream(days)
                .map(day -> new AvailabilityWindow(day, LocalTime.of(8, 0), LocalTime.of(14, 0)))
                .toList();
        return maidService.addMaid(new Maid("Sunita", "Indiranagar", Gender.FEMALE, 4.5,
                Set.of(ServiceType.CLEANING), Money.of(200), windows));
    }

    public static LocalDateTime now() {
        return LocalDateTime.now(CLOCK);
    }
}

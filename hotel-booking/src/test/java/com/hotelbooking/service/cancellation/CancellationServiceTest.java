package com.hotelbooking.service.cancellation;

import com.hotelbooking.domain.booking.Booking;
import com.hotelbooking.domain.booking.BookingStatus;
import com.hotelbooking.domain.common.DateRange;
import com.hotelbooking.domain.common.InvalidStateTransitionException;
import com.hotelbooking.domain.common.Location;
import com.hotelbooking.domain.common.Money;
import com.hotelbooking.domain.payment.Payment;
import com.hotelbooking.domain.payment.PaymentMethod;
import com.hotelbooking.domain.property.Property;
import com.hotelbooking.domain.property.RoomType;
import com.hotelbooking.repository.inmemory.InMemoryBookingRepository;
import com.hotelbooking.repository.inmemory.InMemoryInventoryRepository;
import com.hotelbooking.repository.inmemory.InMemoryOwnerRepository;
import com.hotelbooking.repository.inmemory.InMemoryPaymentRepository;
import com.hotelbooking.repository.inmemory.InMemoryPropertyRepository;
import com.hotelbooking.service.BookingService;
import com.hotelbooking.service.InventoryService;
import com.hotelbooking.service.PropertyService;
import com.hotelbooking.service.payment.CardPaymentProcessor;
import com.hotelbooking.service.payment.MockPaymentGateway;
import com.hotelbooking.service.payment.PaymentService;
import com.hotelbooking.service.pricing.FlatPricingStrategy;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CancellationServiceTest {

    private static final DateRange STAY = new DateRange(LocalDate.now().plusDays(10), LocalDate.now().plusDays(12));
    private static final String CARD = "4111111111111111";

    private InventoryService inventoryService;
    private BookingService bookingService;
    private PaymentService paymentService;
    private CancellationService cancellationService;
    private RoomType suite;   // 1 room
    private Booking booking;

    @BeforeEach
    void setUp() {
        PropertyService propertyService = new PropertyService(new InMemoryOwnerRepository(), new InMemoryPropertyRepository());
        inventoryService = new InventoryService(new InMemoryInventoryRepository());
        bookingService = new BookingService(propertyService, inventoryService, new InMemoryBookingRepository(),
                new FlatPricingStrategy());
        InMemoryPaymentRepository paymentRepository = new InMemoryPaymentRepository();
        MockPaymentGateway gateway = new MockPaymentGateway();
        paymentService = new PaymentService(bookingService, inventoryService, paymentRepository,
                List.of(new CardPaymentProcessor(gateway)));
        cancellationService = new CancellationService(bookingService, inventoryService, paymentRepository,
                gateway, new StandardCancellationPolicy());

        String ownerId = propertyService.createOwner("Owner").getId();
        suite = new RoomType("Suite", 2, Money.of(5000), 1);
        Property hotel = propertyService.addProperty(new Property(ownerId, "Grand", new Location("Goa", null), 4,
                Set.of(), List.of(suite)));
        booking = bookingService.createBooking("guest", hotel.getId(), suite.getId(), STAY, 2);
    }

    @Test
    void cancellingConfirmedBookingRefundsReleasesRoomAndRecordsRefund() {
        Payment payment = paymentService.pay(booking.getId(), PaymentMethod.CARD, CARD, null);

        CancellationResult result = cancellationService.cancel(booking.getId());

        assertThat(result.status()).isEqualTo(BookingStatus.CANCELLED);
        assertThat(result.refundAmount()).isEqualTo(Money.of(10000));   // 10 days ahead -> full refund
        assertThat(payment.getRefundedAmount()).isEqualTo(Money.of(10000));
        assertThat(inventoryService.availableRooms(suite, STAY)).isEqualTo(1);
    }

    @Test
    void cancellingUnpaidBookingReleasesRoomWithNoRefund() {
        CancellationResult result = cancellationService.cancel(booking.getId());

        assertThat(result.status()).isEqualTo(BookingStatus.CANCELLED);
        assertThat(result.refundAmount()).isEqualTo(Money.ZERO);
        assertThat(inventoryService.availableRooms(suite, STAY)).isEqualTo(1);
    }

    @Test
    void cannotCancelTwiceAndRoomIsReleasedOnlyOnce() {
        cancellationService.cancel(booking.getId());

        assertThatThrownBy(() -> cancellationService.cancel(booking.getId()))
                .isInstanceOf(InvalidStateTransitionException.class);
        assertThat(inventoryService.availableRooms(suite, STAY)).isEqualTo(1);   // not 2
    }

    @Test
    void cannotCancelBookingWhosePaymentFailed() {
        paymentService.pay(booking.getId(), PaymentMethod.CARD, "4000000000000002", null);

        assertThatThrownBy(() -> cancellationService.cancel(booking.getId()))
                .isInstanceOf(InvalidStateTransitionException.class);
        assertThat(inventoryService.availableRooms(suite, STAY)).isEqualTo(1);   // released once, by the decline
    }

    @Test
    void cancelledBookingCannotBePaid() {
        cancellationService.cancel(booking.getId());

        assertThatThrownBy(() -> paymentService.pay(booking.getId(), PaymentMethod.CARD, CARD, null))
                .isInstanceOf(InvalidStateTransitionException.class);
    }
}

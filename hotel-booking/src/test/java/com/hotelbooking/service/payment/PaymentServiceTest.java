package com.hotelbooking.service.payment;

import com.hotelbooking.domain.booking.Booking;
import com.hotelbooking.domain.booking.BookingStatus;
import com.hotelbooking.domain.common.DateRange;
import com.hotelbooking.domain.common.InvalidStateTransitionException;
import com.hotelbooking.domain.common.Location;
import com.hotelbooking.domain.common.Money;
import com.hotelbooking.domain.common.ValidationException;
import com.hotelbooking.domain.payment.Payment;
import com.hotelbooking.domain.payment.PaymentMethod;
import com.hotelbooking.domain.payment.PaymentStatus;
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
import com.hotelbooking.service.pricing.FlatPricingStrategy;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PaymentServiceTest {

    private static final DateRange STAY = new DateRange(LocalDate.now().plusDays(5), LocalDate.now().plusDays(7));

    private InventoryService inventoryService;
    private BookingService bookingService;
    private PaymentService paymentService;
    private InMemoryPaymentRepository paymentRepository;
    private RoomType suite;   // 1 room
    private Booking booking;

    @BeforeEach
    void setUp() {
        PropertyService propertyService = new PropertyService(new InMemoryOwnerRepository(), new InMemoryPropertyRepository());
        inventoryService = new InventoryService(new InMemoryInventoryRepository());
        bookingService = new BookingService(propertyService, inventoryService, new InMemoryBookingRepository(),
                new FlatPricingStrategy());
        paymentRepository = new InMemoryPaymentRepository();
        PaymentGateway gateway = new MockPaymentGateway();
        paymentService = new PaymentService(bookingService, inventoryService, paymentRepository, List.of(
                new CardPaymentProcessor(gateway), new UpiPaymentProcessor(gateway), new WalletPaymentProcessor(gateway)));

        String ownerId = propertyService.createOwner("Owner").getId();
        suite = new RoomType("Suite", 2, Money.of(5000), 1);
        Property hotel = propertyService.addProperty(new Property(ownerId, "Grand", new Location("Goa", null), 4,
                Set.of(), List.of(suite)));
        booking = bookingService.createBooking("guest", hotel.getId(), suite.getId(), STAY, 2);
    }

    @Test
    void successfulPaymentConfirmsBooking() {
        Payment payment = paymentService.pay(booking.getId(), PaymentMethod.UPI, "guest@okbank", null);

        assertThat(payment.getStatus()).isEqualTo(PaymentStatus.SUCCESS);
        assertThat(payment.getAmount()).isEqualTo(Money.of(10000));
        assertThat(payment.getGatewayTransactionId()).startsWith("txn_");
        assertThat(booking.getStatus()).isEqualTo(BookingStatus.CONFIRMED);
        assertThat(inventoryService.availableRooms(suite, STAY)).isZero();
    }

    @Test
    void declinedPaymentFailsBookingAndReleasesRoom() {
        Payment payment = paymentService.pay(booking.getId(), PaymentMethod.CARD, "4000000000000002", null);

        assertThat(payment.getStatus()).isEqualTo(PaymentStatus.FAILED);
        assertThat(booking.getStatus()).isEqualTo(BookingStatus.PAYMENT_FAILED);
        assertThat(inventoryService.availableRooms(suite, STAY)).isEqualTo(1);
    }

    @Test
    void invalidDetailsAreRejectedAndBookingStaysPendingForRetry() {
        assertThatThrownBy(() -> paymentService.pay(booking.getId(), PaymentMethod.CARD, "1234", null))
                .isInstanceOf(ValidationException.class);

        assertThat(booking.getStatus()).isEqualTo(BookingStatus.PENDING_PAYMENT);
        assertThat(paymentRepository.findByBookingId(booking.getId())).isEmpty();

        paymentService.pay(booking.getId(), PaymentMethod.CARD, "4111111111111111", null);
        assertThat(booking.getStatus()).isEqualTo(BookingStatus.CONFIRMED);
    }

    @Test
    void cannotPayTwice() {
        paymentService.pay(booking.getId(), PaymentMethod.WALLET, "wallet-1", null);

        assertThatThrownBy(() -> paymentService.pay(booking.getId(), PaymentMethod.WALLET, "wallet-1", null))
                .isInstanceOf(InvalidStateTransitionException.class);
        assertThat(paymentRepository.findByBookingId(booking.getId())).hasSize(1);
    }

    @Test
    void eachMethodValidatesItsOwnDetails() {
        assertThatThrownBy(() -> paymentService.pay(booking.getId(), PaymentMethod.UPI, "not-a-upi-id", null))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> paymentService.pay(booking.getId(), PaymentMethod.WALLET, " ", null))
                .isInstanceOf(ValidationException.class);
    }

    @Test
    void sameIdempotencyKeyReturnsOriginalPaymentWithoutChargingAgain() {
        Payment first = paymentService.pay(booking.getId(), PaymentMethod.CARD, "4111111111111111", "key-1");
        Payment retry = paymentService.pay(booking.getId(), PaymentMethod.CARD, "4111111111111111", "key-1");

        assertThat(retry).isSameAs(first);
        assertThat(paymentRepository.findByBookingId(booking.getId())).hasSize(1);
        assertThat(booking.getStatus()).isEqualTo(BookingStatus.CONFIRMED);
    }

    @Test
    void retryOfDeclinedPaymentReturnsTheSameFailure() {
        Payment first = paymentService.pay(booking.getId(), PaymentMethod.CARD, "4000000000000002", "key-2");
        Payment retry = paymentService.pay(booking.getId(), PaymentMethod.CARD, "4000000000000002", "key-2");

        assertThat(retry).isSameAs(first);
        assertThat(retry.getStatus()).isEqualTo(PaymentStatus.FAILED);
        assertThat(inventoryService.availableRooms(suite, STAY)).isEqualTo(1);   // released only once
    }

    @Test
    void sameKeyForDifferentBookingIsRejected() {
        paymentService.pay(booking.getId(), PaymentMethod.CARD, "4111111111111111", "key-3");
        Booking other = bookingService.createBooking("guest", booking.getPropertyId(), suite.getId(),
                new DateRange(STAY.checkOut(), STAY.checkOut().plusDays(1)), 1);

        assertThatThrownBy(() -> paymentService.pay(other.getId(), PaymentMethod.CARD, "4111111111111111", "key-3"))
                .isInstanceOf(ValidationException.class);
    }
}

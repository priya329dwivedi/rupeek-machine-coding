package com.hotelbooking.service;

import com.hotelbooking.domain.booking.Booking;
import com.hotelbooking.domain.common.DateRange;
import com.hotelbooking.domain.common.Money;
import com.hotelbooking.domain.common.NotFoundException;
import com.hotelbooking.domain.common.ValidationException;
import com.hotelbooking.domain.property.Property;
import com.hotelbooking.domain.property.RoomType;
import com.hotelbooking.repository.BookingRepository;
import com.hotelbooking.service.pricing.PricingStrategy;
import org.springframework.stereotype.Service;

import java.time.LocalDate;

@Service
public class BookingService {

    private final PropertyService propertyService;
    private final InventoryService inventoryService;
    private final BookingRepository bookingRepository;
    private final PricingStrategy pricingStrategy;

    public BookingService(PropertyService propertyService,
                          InventoryService inventoryService,
                          BookingRepository bookingRepository,
                          PricingStrategy pricingStrategy) {
        this.propertyService = propertyService;
        this.inventoryService = inventoryService;
        this.bookingRepository = bookingRepository;
        this.pricingStrategy = pricingStrategy;
    }

    /** Validates, holds the room, and creates the booking in PENDING_PAYMENT. */
    public Booking createBooking(String guestId, String propertyId, String roomTypeId,
                                 DateRange stay, int guests) {
        Property property = propertyService.getProperty(propertyId);
        RoomType roomType = property.getRoomType(roomTypeId);
        validate(roomType, stay, guests);

        inventoryService.reserve(roomType, stay);

        Money amount = pricingStrategy.priceFor(roomType, stay);
        Booking booking = new Booking(guestId, propertyId, roomTypeId, stay, guests, amount);
        return bookingRepository.save(booking);
    }

    public Booking getBooking(String bookingId) {
        return bookingRepository.findById(bookingId)
                .orElseThrow(() -> new NotFoundException("Booking", bookingId));
    }

    private void validate(RoomType roomType, DateRange stay, int guests) {
        if (stay.checkIn().isBefore(LocalDate.now())) {
            throw new ValidationException("checkIn cannot be in the past");
        }
        if (guests > roomType.getMaxGuests()) {
            throw new ValidationException(roomType.getName() + " allows at most " + roomType.getMaxGuests() + " guests");
        }
    }
}

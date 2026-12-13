package com.maidbooking.domain.maid;

import com.maidbooking.domain.common.Money;
import com.maidbooking.domain.common.TimeSlot;
import com.maidbooking.domain.common.ValidationException;

import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * A maid's profile and her weekly working hours.
 * "Working hours" only says when she CAN work; whether she is actually free also
 * depends on her bookings, which the booking side checks.
 */
public class Maid {

    private final String id = UUID.randomUUID().toString();
    private final String name;
    private final String locality;
    private final Gender gender;
    private final double rating;
    private final Set<ServiceType> services;
    private final Money pricePerHour;
    private final List<AvailabilityWindow> availability;

    public Maid(String name, String locality, Gender gender, double rating,
                Set<ServiceType> services, Money pricePerHour, List<AvailabilityWindow> availability) {
        if (rating < 0 || rating > 5) throw new ValidationException("rating must be 0-5");
        if (services == null || services.isEmpty()) throw new ValidationException("at least one service is required");
        if (availability == null || availability.isEmpty()) throw new ValidationException("at least one availability window is required");
        this.name = name;
        this.locality = locality;
        this.gender = gender;
        this.rating = rating;
        this.services = Set.copyOf(services);
        this.pricePerHour = pricePerHour;
        this.availability = List.copyOf(availability);
    }

    public boolean offers(ServiceType service) {
        return services.contains(service);
    }

    public boolean worksDuring(TimeSlot slot) {
        return availability.stream().anyMatch(window -> window.covers(slot));
    }

    public String getId() { return id; }
    public String getName() { return name; }
    public String getLocality() { return locality; }
    public Gender getGender() { return gender; }
    public double getRating() { return rating; }
    public Set<ServiceType> getServices() { return services; }
    public Money getPricePerHour() { return pricePerHour; }
    public List<AvailabilityWindow> getAvailability() { return availability; }
}

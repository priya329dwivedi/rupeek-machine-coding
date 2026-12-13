package com.maidbooking.domain.booking;

import com.maidbooking.domain.common.NotFoundException;
import com.maidbooking.domain.maid.ServiceType;

import java.util.List;
import java.util.UUID;

/**
 * A customer's booking of one maid for one service. Holds one or more visits (occurrences).
 * The booking itself has no status - each visit has its own.
 */
public class Booking {

    private final String id = UUID.randomUUID().toString();
    private final String customerId;
    private final String maidId;
    private final ServiceType service;
    private final BookingType type;
    private final List<Occurrence> occurrences;

    public Booking(String customerId, String maidId, ServiceType service,
                   BookingType type, List<Occurrence> occurrences) {
        this.customerId = customerId;
        this.maidId = maidId;
        this.service = service;
        this.type = type;
        this.occurrences = List.copyOf(occurrences);
    }

    public Occurrence getOccurrence(String occurrenceId) {
        return occurrences.stream()
                .filter(o -> o.getId().equals(occurrenceId))
                .findFirst()
                .orElseThrow(() -> new NotFoundException("Occurrence", occurrenceId));
    }

    public String getId() { return id; }
    public String getCustomerId() { return customerId; }
    public String getMaidId() { return maidId; }
    public ServiceType getService() { return service; }
    public BookingType getType() { return type; }
    public List<Occurrence> getOccurrences() { return occurrences; }
}

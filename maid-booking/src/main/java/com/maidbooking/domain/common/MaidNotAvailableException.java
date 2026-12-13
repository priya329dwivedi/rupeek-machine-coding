package com.maidbooking.domain.common;

import java.util.List;

/** The maid can't take one or more of the requested slots. Lists exactly which ones. */
public class MaidNotAvailableException extends DomainException {

    private final List<TimeSlot> unavailableSlots;

    public MaidNotAvailableException(List<TimeSlot> unavailableSlots) {
        super("Maid is not available for " + unavailableSlots.size() + " of the requested slot(s)");
        this.unavailableSlots = List.copyOf(unavailableSlots);
    }

    public List<TimeSlot> getUnavailableSlots() {
        return unavailableSlots;
    }
}

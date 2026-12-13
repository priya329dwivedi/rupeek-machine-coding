package com.maidbooking.service.cancellation;

import com.maidbooking.domain.common.Money;
import com.maidbooking.domain.common.TimeSlot;

import java.util.List;

public record CancellationResult(String bookingId, List<CancelledVisit> cancelledVisits, Money totalRefund) {

    public record CancelledVisit(String occurrenceId, TimeSlot slot, Money refund) {
    }
}

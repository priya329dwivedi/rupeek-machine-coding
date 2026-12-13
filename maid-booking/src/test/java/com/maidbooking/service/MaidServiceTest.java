package com.maidbooking.service;

import com.maidbooking.domain.common.Money;
import com.maidbooking.domain.common.NotFoundException;
import com.maidbooking.domain.maid.AvailabilityWindow;
import com.maidbooking.domain.maid.Gender;
import com.maidbooking.domain.maid.Maid;
import com.maidbooking.domain.maid.ServiceType;
import com.maidbooking.repository.inmemory.InMemoryMaidRepository;
import org.junit.jupiter.api.Test;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class MaidServiceTest {

    private final MaidService service = new MaidService(new InMemoryMaidRepository());

    @Test
    void addsAndFetchesMaid() {
        Maid maid = service.addMaid(new Maid("Sunita", "Indiranagar", Gender.FEMALE, 4.5,
                Set.of(ServiceType.CLEANING, ServiceType.COOKING), Money.of(250),
                List.of(new AvailabilityWindow(DayOfWeek.MONDAY, LocalTime.of(8, 0), LocalTime.of(14, 0)))));

        assertThat(service.getMaid(maid.getId()).getName()).isEqualTo("Sunita");
    }

    @Test
    void unknownMaidIsNotFound() {
        assertThatThrownBy(() -> service.getMaid("nope")).isInstanceOf(NotFoundException.class);
    }
}

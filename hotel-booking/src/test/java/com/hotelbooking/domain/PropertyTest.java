package com.hotelbooking.domain;

import com.hotelbooking.domain.common.Location;
import com.hotelbooking.domain.common.Money;
import com.hotelbooking.domain.common.NotFoundException;
import com.hotelbooking.domain.common.ValidationException;
import com.hotelbooking.domain.property.Property;
import com.hotelbooking.domain.property.RoomType;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PropertyTest {

    private static final Location GOA = new Location("Goa", null);
    private final RoomType suite = new RoomType("Suite", 2, Money.of(5000), 1);

    @Test
    void rejectsInvalidStarRating() {
        assertThatThrownBy(() -> new Property("o", "X", GOA, 0, Set.of(), List.of(suite)))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> new Property("o", "X", GOA, 6, Set.of(), List.of(suite)))
                .isInstanceOf(ValidationException.class);
    }

    @Test
    void requiresAtLeastOneRoomType() {
        assertThatThrownBy(() -> new Property("o", "X", GOA, 3, Set.of(), List.of()))
                .isInstanceOf(ValidationException.class);
    }

    @Test
    void roomTypeNeedsPositiveCapacityAndRooms() {
        assertThatThrownBy(() -> new RoomType("S", 0, Money.of(100), 1)).isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> new RoomType("S", 1, Money.of(100), 0)).isInstanceOf(ValidationException.class);
    }

    @Test
    void findsRoomTypeById() {
        Property property = new Property("o", "X", GOA, 3, Set.of(), List.of(suite));

        assertThat(property.getRoomType(suite.getId())).isSameAs(suite);
        assertThatThrownBy(() -> property.getRoomType("nope")).isInstanceOf(NotFoundException.class);
    }

    @Test
    void moneyRejectsNegativeAndRoundsToPaise() {
        assertThatThrownBy(() -> Money.of(-1)).isInstanceOf(ValidationException.class);
        assertThat(Money.of(10.005).amount()).isEqualByComparingTo("10.01");
        assertThat(Money.of(3000).percent(50)).isEqualTo(Money.of(1500));
    }
}

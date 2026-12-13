package com.hotelbooking.service;

import com.hotelbooking.domain.common.Location;
import com.hotelbooking.domain.common.Money;
import com.hotelbooking.domain.common.NotFoundException;
import com.hotelbooking.domain.property.Amenity;
import com.hotelbooking.domain.property.Owner;
import com.hotelbooking.domain.property.Property;
import com.hotelbooking.domain.property.RoomType;
import com.hotelbooking.repository.inmemory.InMemoryOwnerRepository;
import com.hotelbooking.repository.inmemory.InMemoryPropertyRepository;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PropertyServiceTest {

    private final PropertyService service =
            new PropertyService(new InMemoryOwnerRepository(), new InMemoryPropertyRepository());

    private static Property hotel(String ownerId, String name) {
        return new Property(ownerId, name, new Location("Bangalore", "Indiranagar"), 4,
                Set.of(Amenity.WIFI), List.of(new RoomType("Deluxe", 2, Money.of(3000), 5)));
    }

    @Test
    void standaloneOwnerHasOneProperty() {
        Owner owner = service.createOwner("Sea View Inn");
        Property p = service.addProperty(hotel(owner.getId(), "Sea View Inn"));

        assertThat(service.getOwner(owner.getId()).getPropertyIds()).containsExactly(p.getId());
        assertThat(service.getProperty(p.getId()).getName()).isEqualTo("Sea View Inn");
    }

    @Test
    void chainOwnerHasManyPropertiesThroughSamePath() {
        Owner chain = service.createOwner("Taj Group");
        Property a = service.addProperty(hotel(chain.getId(), "Taj MG Road"));
        Property b = service.addProperty(hotel(chain.getId(), "Taj Whitefield"));

        assertThat(service.getOwner(chain.getId()).getPropertyIds()).containsExactly(a.getId(), b.getId());
    }

    @Test
    void cannotAddPropertyForUnknownOwner() {
        assertThatThrownBy(() -> service.addProperty(hotel("missing", "X")))
                .isInstanceOf(NotFoundException.class);
    }
}

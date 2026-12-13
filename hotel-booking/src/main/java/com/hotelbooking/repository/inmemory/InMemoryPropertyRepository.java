package com.hotelbooking.repository.inmemory;

import com.hotelbooking.domain.property.Property;
import com.hotelbooking.repository.PropertyRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

@Repository
public class InMemoryPropertyRepository implements PropertyRepository {

    private final Map<String, Property> store = new ConcurrentHashMap<>();

    public Property save(Property property) {
        store.put(property.getId(), property);
        return property;
    }

    public Optional<Property> findById(String id) {
        return Optional.ofNullable(store.get(id));
    }

    public List<Property> findByCity(String city) {
        return store.values().stream()
                .filter(p -> p.getLocation().city().equalsIgnoreCase(city))
                .toList();
    }
}

package com.hotelbooking.repository.inmemory;

import com.hotelbooking.domain.property.Owner;
import com.hotelbooking.repository.OwnerRepository;
import org.springframework.stereotype.Repository;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

@Repository
public class InMemoryOwnerRepository implements OwnerRepository {

    private final Map<String, Owner> store = new ConcurrentHashMap<>();

    public Owner save(Owner owner) {
        store.put(owner.getId(), owner);
        return owner;
    }

    public Optional<Owner> findById(String id) {
        return Optional.ofNullable(store.get(id));
    }
}

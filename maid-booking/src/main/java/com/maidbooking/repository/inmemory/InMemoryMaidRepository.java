package com.maidbooking.repository.inmemory;

import com.maidbooking.domain.maid.Maid;
import com.maidbooking.repository.MaidRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

@Repository
public class InMemoryMaidRepository implements MaidRepository {

    private final Map<String, Maid> store = new ConcurrentHashMap<>();

    public Maid save(Maid maid) {
        store.put(maid.getId(), maid);
        return maid;
    }

    public Optional<Maid> findById(String id) {
        return Optional.ofNullable(store.get(id));
    }

    public List<Maid> findByLocality(String locality) {
        return store.values().stream()
                .filter(m -> m.getLocality().equalsIgnoreCase(locality))
                .toList();
    }
}

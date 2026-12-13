package com.hotelbooking.domain.property;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Owns one or more properties. A standalone hotel is just an owner with one property. */
public class Owner {

    private final String id = UUID.randomUUID().toString();
    private final String name;
    private final List<String> propertyIds = new ArrayList<>();

    public Owner(String name) {
        this.name = name;
    }

    public void addProperty(String propertyId) {
        propertyIds.add(propertyId);
    }

    public String getId() { return id; }
    public String getName() { return name; }
    public List<String> getPropertyIds() { return List.copyOf(propertyIds); }
}

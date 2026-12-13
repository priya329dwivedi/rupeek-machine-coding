package com.hotelbooking.domain.common;

public record Location(String city, String locality) {

    public Location {
        if (city == null || city.isBlank()) {
            throw new ValidationException("city is required");
        }
    }
}

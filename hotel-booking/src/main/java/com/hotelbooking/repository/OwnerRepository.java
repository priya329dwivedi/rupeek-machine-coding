package com.hotelbooking.repository;

import com.hotelbooking.domain.property.Owner;

import java.util.Optional;

public interface OwnerRepository {
    Owner save(Owner owner);
    Optional<Owner> findById(String id);
}

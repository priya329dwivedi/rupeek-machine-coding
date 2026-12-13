package com.hotelbooking.service;

import com.hotelbooking.domain.common.NotFoundException;
import com.hotelbooking.domain.property.Owner;
import com.hotelbooking.domain.property.Property;
import com.hotelbooking.repository.OwnerRepository;
import com.hotelbooking.repository.PropertyRepository;
import org.springframework.stereotype.Service;

@Service
public class PropertyService {

    private final OwnerRepository ownerRepository;
    private final PropertyRepository propertyRepository;

    public PropertyService(OwnerRepository ownerRepository, PropertyRepository propertyRepository) {
        this.ownerRepository = ownerRepository;
        this.propertyRepository = propertyRepository;
    }

    public Owner createOwner(String name) {
        return ownerRepository.save(new Owner(name));
    }

    public Owner getOwner(String ownerId) {
        return ownerRepository.findById(ownerId)
                .orElseThrow(() -> new NotFoundException("Owner", ownerId));
    }

    /** Same path for a standalone hotel (owner's 1st property) and a chain (Nth property). */
    public Property addProperty(Property property) {
        Owner owner = getOwner(property.getOwnerId());
        propertyRepository.save(property);
        owner.addProperty(property.getId());
        return property;
    }

    public Property getProperty(String propertyId) {
        return propertyRepository.findById(propertyId)
                .orElseThrow(() -> new NotFoundException("Property", propertyId));
    }
}

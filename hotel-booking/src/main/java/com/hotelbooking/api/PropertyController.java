package com.hotelbooking.api;

import com.hotelbooking.api.dto.AddPropertyRequest;
import com.hotelbooking.api.dto.CreateOwnerRequest;
import com.hotelbooking.domain.property.Owner;
import com.hotelbooking.domain.property.Property;
import com.hotelbooking.service.PropertyService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class PropertyController {

    private final PropertyService propertyService;

    public PropertyController(PropertyService propertyService) {
        this.propertyService = propertyService;
    }

    @PostMapping("/owners")
    @ResponseStatus(HttpStatus.CREATED)
    public Owner createOwner(@Valid @RequestBody CreateOwnerRequest request) {
        return propertyService.createOwner(request.name());
    }

    @GetMapping("/owners/{ownerId}")
    public Owner getOwner(@PathVariable String ownerId) {
        return propertyService.getOwner(ownerId);
    }

    @PostMapping("/owners/{ownerId}/properties")
    @ResponseStatus(HttpStatus.CREATED)
    public Property addProperty(@PathVariable String ownerId,
                                @Valid @RequestBody AddPropertyRequest request) {
        return propertyService.addProperty(request.toDomain(ownerId));
    }

    @GetMapping("/properties/{propertyId}")
    public Property getProperty(@PathVariable String propertyId) {
        return propertyService.getProperty(propertyId);
    }
}

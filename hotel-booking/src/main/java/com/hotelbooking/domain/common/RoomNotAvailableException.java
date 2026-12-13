package com.hotelbooking.domain.common;

public class RoomNotAvailableException extends DomainException {
    public RoomNotAvailableException(String roomTypeId) {
        super("No rooms available for room type " + roomTypeId + " on the requested dates");
    }
}

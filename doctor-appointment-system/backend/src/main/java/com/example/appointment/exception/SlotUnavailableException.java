package com.example.appointment.exception;

/**
 * Thrown when someone tries to book a slot that is already taken. Maps to HTTP 409.
 */
public class SlotUnavailableException extends ConflictException {
    public SlotUnavailableException(Long slotId) {
        super("Slot " + slotId + " is no longer available. Please pick another time.");
    }
}

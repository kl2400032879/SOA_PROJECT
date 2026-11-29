package com.telemedicine.practitioner.exception;

public class PractitionerNotFoundException extends RuntimeException {
    public PractitionerNotFoundException(String message) {
        super(message);
    }
}

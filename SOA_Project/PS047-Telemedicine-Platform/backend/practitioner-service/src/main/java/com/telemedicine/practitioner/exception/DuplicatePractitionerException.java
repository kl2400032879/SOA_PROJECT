package com.telemedicine.practitioner.exception;

public class DuplicatePractitionerException extends RuntimeException {
    public DuplicatePractitionerException(String message) {
        super(message);
    }
}

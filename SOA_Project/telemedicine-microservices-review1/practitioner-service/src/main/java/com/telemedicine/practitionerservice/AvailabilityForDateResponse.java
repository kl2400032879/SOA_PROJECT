package com.telemedicine.practitionerservice;

import java.time.LocalTime;

public record AvailabilityForDateResponse(boolean available, LocalTime startTime, LocalTime endTime) { }

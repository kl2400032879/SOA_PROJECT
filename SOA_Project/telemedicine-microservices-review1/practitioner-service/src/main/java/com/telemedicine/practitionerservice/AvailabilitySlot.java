package com.telemedicine.practitionerservice;

import java.time.DayOfWeek;
import java.time.LocalTime;

public record AvailabilitySlot(DayOfWeek dayOfWeek, LocalTime startTime, LocalTime endTime) { }

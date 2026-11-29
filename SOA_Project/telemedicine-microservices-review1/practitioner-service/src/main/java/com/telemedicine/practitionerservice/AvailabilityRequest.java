package com.telemedicine.practitionerservice;

import java.util.List;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Size;

public record AvailabilityRequest(@Size(max = 7) List<@Valid AvailabilitySlot> weeklyAvailability) { }

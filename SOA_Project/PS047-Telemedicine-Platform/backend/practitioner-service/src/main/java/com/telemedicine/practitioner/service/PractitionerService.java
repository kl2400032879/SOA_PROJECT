package com.telemedicine.practitioner.service;

import com.telemedicine.practitioner.dto.PractitionerRequest;
import com.telemedicine.practitioner.dto.PractitionerResponse;

import java.util.List;

public interface PractitionerService {
    PractitionerResponse createPractitioner(PractitionerRequest request);
    PractitionerResponse getPractitionerById(Long id);
    PractitionerResponse getPractitionerByEmail(String email);
    List<PractitionerResponse> getAllPractitioners();
    List<PractitionerResponse> getPractitionersBySpecialization(String specialization);
    List<PractitionerResponse> searchPractitionersByName(String name);
    PractitionerResponse updatePractitioner(Long id, PractitionerRequest request);
    void deletePractitioner(Long id);
}

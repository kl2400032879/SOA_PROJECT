package com.telemedicine.practitioner.service;

import com.telemedicine.practitioner.dto.PractitionerRequest;
import com.telemedicine.practitioner.dto.PractitionerResponse;
import com.telemedicine.practitioner.entity.Practitioner;
import com.telemedicine.practitioner.exception.DuplicatePractitionerException;
import com.telemedicine.practitioner.exception.PractitionerNotFoundException;
import com.telemedicine.practitioner.mapper.PractitionerMapper;
import com.telemedicine.practitioner.repository.PractitionerRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@Transactional
public class PractitionerServiceImpl implements PractitionerService {

    private final PractitionerRepository practitionerRepository;
    private final PractitionerMapper practitionerMapper;
    private final PasswordEncoder passwordEncoder;

    public PractitionerServiceImpl(PractitionerRepository practitionerRepository,
                                   PractitionerMapper practitionerMapper,
                                   PasswordEncoder passwordEncoder) {
        this.practitionerRepository = practitionerRepository;
        this.practitionerMapper = practitionerMapper;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public PractitionerResponse createPractitioner(PractitionerRequest request) {
        if (practitionerRepository.existsByEmail(request.getEmail())) {
            throw new DuplicatePractitionerException("Practitioner with email " + request.getEmail() + " already exists.");
        }
        if (practitionerRepository.existsByLicenseNumber(request.getLicenseNumber())) {
            throw new DuplicatePractitionerException("Practitioner with license number " + request.getLicenseNumber() + " already exists.");
        }

        Practitioner practitioner = practitionerMapper.toEntity(request);
        if (request.getPassword() != null && !request.getPassword().isBlank()) {
            practitioner.setPasswordHash(passwordEncoder.encode(request.getPassword()));
        }

        Practitioner saved = practitionerRepository.save(practitioner);
        return practitionerMapper.toResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public PractitionerResponse getPractitionerById(Long id) {
        Practitioner practitioner = practitionerRepository.findById(id)
                .orElseThrow(() -> new PractitionerNotFoundException("Practitioner not found with ID: " + id));
        return practitionerMapper.toResponse(practitioner);
    }

    @Override
    @Transactional(readOnly = true)
    public PractitionerResponse getPractitionerByEmail(String email) {
        Practitioner practitioner = practitionerRepository.findByEmail(email)
                .orElseThrow(() -> new PractitionerNotFoundException("Practitioner not found with email: " + email));
        return practitionerMapper.toResponse(practitioner);
    }

    @Override
    @Transactional(readOnly = true)
    public List<PractitionerResponse> getAllPractitioners() {
        return practitionerRepository.findAll().stream()
                .map(practitionerMapper::toResponse)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<PractitionerResponse> getPractitionersBySpecialization(String specialization) {
        return practitionerRepository.findBySpecializationIgnoreCase(specialization).stream()
                .map(practitionerMapper::toResponse)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<PractitionerResponse> searchPractitionersByName(String name) {
        return practitionerRepository.findByFullNameContainingIgnoreCase(name).stream()
                .map(practitionerMapper::toResponse)
                .collect(Collectors.toList());
    }

    @Override
    public PractitionerResponse updatePractitioner(Long id, PractitionerRequest request) {
        Practitioner practitioner = practitionerRepository.findById(id)
                .orElseThrow(() -> new PractitionerNotFoundException("Practitioner not found with ID: " + id));

        if (practitionerRepository.existsByEmailAndIdNot(request.getEmail(), id)) {
            throw new DuplicatePractitionerException("Practitioner with email " + request.getEmail() + " already exists.");
        }
        if (practitionerRepository.existsByLicenseNumberAndIdNot(request.getLicenseNumber(), id)) {
            throw new DuplicatePractitionerException("Practitioner with license number " + request.getLicenseNumber() + " already exists.");
        }

        practitionerMapper.updateEntityFromRequest(request, practitioner);
        if (request.getPassword() != null && !request.getPassword().isBlank()) {
            practitioner.setPasswordHash(passwordEncoder.encode(request.getPassword()));
        }

        Practitioner updated = practitionerRepository.save(practitioner);
        return practitionerMapper.toResponse(updated);
    }

    @Override
    public void deletePractitioner(Long id) {
        if (!practitionerRepository.existsById(id)) {
            throw new PractitionerNotFoundException("Practitioner not found with ID: " + id);
        }
        practitionerRepository.deleteById(id);
    }
}

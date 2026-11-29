package com.telemedicine.patient.service;

import com.telemedicine.patient.dto.PatientRequest;
import com.telemedicine.patient.dto.PatientResponse;
import com.telemedicine.patient.entity.Patient;
import com.telemedicine.patient.exception.DuplicateEmailException;
import com.telemedicine.patient.exception.PatientNotFoundException;
import com.telemedicine.patient.mapper.PatientMapper;
import com.telemedicine.patient.repository.PatientRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@Transactional
public class PatientServiceImpl implements PatientService {

    private final PatientRepository patientRepository;
    private final PatientMapper patientMapper;
    private final PasswordEncoder passwordEncoder;

    public PatientServiceImpl(PatientRepository patientRepository, PatientMapper patientMapper, PasswordEncoder passwordEncoder) {
        this.patientRepository = patientRepository;
        this.patientMapper = patientMapper;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public PatientResponse createPatient(PatientRequest request) {
        if (patientRepository.existsByEmail(request.getEmail())) {
            throw new DuplicateEmailException("A patient with email " + request.getEmail() + " already exists.");
        }

        Patient patient = patientMapper.toEntity(request);
        if (request.getPassword() != null && !request.getPassword().isBlank()) {
            patient.setPasswordHash(passwordEncoder.encode(request.getPassword()));
        }

        Patient saved = patientRepository.save(patient);
        return patientMapper.toResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public PatientResponse getPatientById(Long id) {
        Patient patient = patientRepository.findById(id)
                .orElseThrow(() -> new PatientNotFoundException("Patient not found with ID: " + id));
        return patientMapper.toResponse(patient);
    }

    @Override
    @Transactional(readOnly = true)
    public PatientResponse getPatientByEmail(String email) {
        Patient patient = patientRepository.findByEmail(email)
                .orElseThrow(() -> new PatientNotFoundException("Patient not found with email: " + email));
        return patientMapper.toResponse(patient);
    }

    @Override
    @Transactional(readOnly = true)
    public List<PatientResponse> getAllPatients() {
        return patientRepository.findAll().stream()
                .map(patientMapper::toResponse)
                .collect(Collectors.toList());
    }

    @Override
    public PatientResponse updatePatient(Long id, PatientRequest request) {
        Patient patient = patientRepository.findById(id)
                .orElseThrow(() -> new PatientNotFoundException("Patient not found with ID: " + id));

        if (patientRepository.existsByEmailAndIdNot(request.getEmail(), id)) {
            throw new DuplicateEmailException("Email " + request.getEmail() + " is already in use by another patient.");
        }

        patientMapper.updateEntityFromRequest(request, patient);
        if (request.getPassword() != null && !request.getPassword().isBlank()) {
            patient.setPasswordHash(passwordEncoder.encode(request.getPassword()));
        }

        Patient updated = patientRepository.save(patient);
        return patientMapper.toResponse(updated);
    }

    @Override
    public void deletePatient(Long id) {
        if (!patientRepository.existsById(id)) {
            throw new PatientNotFoundException("Patient not found with ID: " + id);
        }
        patientRepository.deleteById(id);
    }
}

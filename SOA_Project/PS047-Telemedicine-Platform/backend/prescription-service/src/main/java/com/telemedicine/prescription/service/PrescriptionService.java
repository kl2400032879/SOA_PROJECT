package com.telemedicine.prescription.service;

import com.telemedicine.prescription.dto.*;
import com.telemedicine.prescription.entity.*;
import com.telemedicine.prescription.repository.*;
import jakarta.transaction.*;
import org.springframework.http.*;
import org.springframework.stereotype.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.server.*;
import org.springframework.util.StringUtils;
import java.util.*;
@Service
public class PrescriptionService {
    private final PrescriptionRepository repo;
    private final RemoteValidationClient remote;
    private final NotificationClient notifications;

    @Autowired
    public PrescriptionService(PrescriptionRepository repo, RemoteValidationClient remote, NotificationClient notifications) {
        this.repo = repo; this.remote = remote; this.notifications = notifications;
    }
    public PrescriptionService(PrescriptionRepository repo, RemoteValidationClient remote) {
        this(repo, remote, null);
    }

    @Transactional
    public PrescriptionResponse create(PrescriptionRequest request) {
        return create(request, null);
    }

    @Transactional
    public PrescriptionResponse create(PrescriptionRequest request, String authorization) {
        if (!remote.exists("appointment-service", request.appointmentId(), authorization)
                || !remote.exists("patient-service", request.patientId(), authorization)
                || !remote.exists("practitioner-service", request.practitionerId(), authorization)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Referenced appointment, patient, or practitioner does not exist");
        }
        validateAppointmentParticipants(request, authorization);
        if (repo.findByAppointmentId(request.appointmentId()).isPresent()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "A prescription already exists for this appointment");
        }
        Prescription saved = repo.save(copy(new Prescription(), request));
        if (notifications != null) notifications.send(saved.getPatientId(),
                remote.profileEmail("patient-service", saved.getPatientId(), authorization),
                "Prescription ready", "A prescription was added to your care record. Sign in to view it.", "PRESCRIPTION_GENERATED");
        return map(saved);
    }

    public void requireProfileOwner(String serviceName, Long profileId, String subject, String authorization) {
        String email = remote.profileEmail(serviceName, profileId, authorization);
        if (!StringUtils.hasText(subject) || !StringUtils.hasText(email) || !email.equalsIgnoreCase(subject)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You may access only your own profile's prescriptions");
        }
    }

    public void requirePrescriptionAccess(PrescriptionResponse prescription, String subject, String role, String authorization) {
        if ("ADMIN".equals(role)) return;
        String profileService;
        Long profileId;
        if ("PATIENT".equals(role)) {
            profileService = "patient-service";
            profileId = prescription.patientId();
        } else if ("PRACTITIONER".equals(role)) {
            profileService = "practitioner-service";
            profileId = prescription.practitionerId();
        } else {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "This role cannot access prescriptions");
        }
        requireProfileOwner(profileService, profileId, subject, authorization);
    }

    @Transactional
    public PrescriptionResponse update(Long id, PrescriptionRequest request) {
        return map(repo.save(copy(find(id), request)));
    }

    @Transactional
    public PrescriptionResponse update(Long id, PrescriptionRequest request, String authorization) {
        if (!remote.exists("appointment-service", request.appointmentId(), authorization)
                || !remote.exists("patient-service", request.patientId(), authorization)
                || !remote.exists("practitioner-service", request.practitionerId(), authorization)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Referenced appointment, patient, or practitioner does not exist");
        }
        validateAppointmentParticipants(request, authorization);
        Prescription current = find(id);
        repo.findByAppointmentId(request.appointmentId()).filter(existing -> !existing.getId().equals(id)).ifPresent(existing -> {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "A prescription already exists for this appointment");
        });
        return map(repo.save(copy(current, request)));
    }

    private void validateAppointmentParticipants(PrescriptionRequest request, String authorization) {
        if (authorization == null) return;
        Map<?, ?> appointment = remote.appointmentDetails(request.appointmentId(), authorization);
        if (appointment == null
                || !String.valueOf(appointment.get("patientId")).equals(String.valueOf(request.patientId()))
                || !String.valueOf(appointment.get("practitionerId")).equals(String.valueOf(request.practitionerId()))) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Appointment does not match this patient and practitioner");
        }
    }

    @Transactional
    public void delete(Long id) {
        repo.delete(find(id));
    }

    public PrescriptionResponse one(Long id) {
        return map(find(id));
    }

    public List<PrescriptionResponse> patient(Long id) {
        return repo.findByPatientId(id).stream().map(this::map).toList();
    }

    public PrescriptionResponse appointment(Long id) {
        return map(repo.findByAppointmentId(id).orElseThrow(
                () -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Prescription not found")));
    }

    private Prescription find(Long id) {
        return repo.findWithItemsById(id).orElseThrow(
                () -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Prescription not found"));
    }

    private Prescription copy(Prescription prescription, PrescriptionRequest request) {
        prescription.setAppointmentId(request.appointmentId());
        prescription.setPatientId(request.patientId());
        prescription.setPractitionerId(request.practitionerId());
        prescription.setDiagnosis(request.diagnosis());
        prescription.setTreatmentInstructions(request.treatmentInstructions());
        List<PrescriptionItem> items = request.items().stream().map(item -> {
            PrescriptionItem value = new PrescriptionItem();
            value.setMedicationName(item.medicationName());
            value.setDosage(item.dosage());
            value.setFrequency(item.frequency());
            value.setDuration(item.duration());
            value.setNotes(item.notes());
            return value;
        }).toList();
        prescription.setItems(items);
        return prescription;
    }

    private PrescriptionResponse map(Prescription prescription) {
        return new PrescriptionResponse(prescription.getId(), prescription.getAppointmentId(),
                prescription.getPatientId(), prescription.getPractitionerId(), prescription.getDiagnosis(),
                prescription.getTreatmentInstructions(), prescription.getPrescribedAt(),
                prescription.getItems().stream().map(item -> new PrescriptionResponse.Item(
                        item.getMedicationName(), item.getDosage(), item.getFrequency(), item.getDuration(),
                        item.getNotes())).toList());
    }
}

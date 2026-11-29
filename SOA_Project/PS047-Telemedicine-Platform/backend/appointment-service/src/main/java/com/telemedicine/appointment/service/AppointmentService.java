package com.telemedicine.appointment.service;
import com.telemedicine.appointment.dto.*; import com.telemedicine.appointment.entity.Appointment.*; import com.telemedicine.appointment.entity.Appointment; import com.telemedicine.appointment.repository.AppointmentRepository; import jakarta.transaction.Transactional; import org.springframework.dao.DataIntegrityViolationException; import org.springframework.http.HttpStatus; import org.springframework.stereotype.Service; import org.springframework.web.server.ResponseStatusException; import java.util.*;
@Service public class AppointmentService {
 private final AppointmentRepository repository; private final RemoteValidationClient remote;
 public AppointmentService(AppointmentRepository repository, RemoteValidationClient remote) { this.repository = repository; this.remote = remote; }
 @Transactional public AppointmentResponse book(AppointmentRequest r){ return book(r, null); }
 @Transactional public AppointmentResponse book(AppointmentRequest r, String authorization){ validate(r, authorization); if(!r.endTime().isAfter(r.startTime())) throw bad("End time must be after start time"); if(repository.hasActiveBooking(r.practitionerId(),r.appointmentDate(),r.startTime(),r.endTime())) throw conflict("This slot is already booked"); Appointment a=new Appointment(); apply(a,r); a.setStatus(AppointmentStatus.PENDING); try{return map(repository.saveAndFlush(a));}catch(DataIntegrityViolationException e){throw conflict("This slot is already booked");}}
 public List<AppointmentResponse> all(){return repository.findAll().stream().map(this::map).toList();} public AppointmentResponse one(Long id){return map(find(id));} public List<AppointmentResponse> patient(Long id){return repository.findByPatientIdOrderByAppointmentDateDescStartTimeDesc(id).stream().map(this::map).toList();} public List<AppointmentResponse> practitioner(Long id){return repository.findByPractitionerIdOrderByAppointmentDateDescStartTimeDesc(id).stream().map(this::map).toList();}
 public void requireProfileOwner(String profileType, Long profileId, String subject, String authorization) {
  if (!isProfileOwner(profileType, profileId, subject, authorization)) {
   throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You may access only your own profile's appointments");
  }
 }
 public boolean isProfileOwner(String profileType, Long profileId, String subject, String authorization) {
  String email = remote.profileEmail(profileType + "-service", profileId, authorization);
  return subject != null && email != null && email.equalsIgnoreCase(subject);
 }
 public void requireAppointmentParty(AppointmentResponse appointment, String subject, String role, String authorization) {
  if ("ADMIN".equals(role)) return;
  String profileType = "PATIENT".equals(role) ? "patient" : "PRACTITIONER".equals(role) ? "practitioner" : null;
  Long profileId = "PATIENT".equals(role) ? appointment.patientId()
          : "PRACTITIONER".equals(role) ? appointment.practitionerId() : null;
  if (profileType == null || profileId == null) {
   throw new ResponseStatusException(HttpStatus.FORBIDDEN, "This role cannot access the appointment");
  }
  requireProfileOwner(profileType, profileId, subject, authorization);
 }
 @Transactional public AppointmentResponse status(Long id, AppointmentStatus status,String details){Appointment a=find(id); if(status==AppointmentStatus.COMPLETED && (details==null||details.isBlank())) throw bad("Consultation details are required to complete an appointment"); a.setStatus(status); if(details!=null)a.setConsultationDetails(details); return map(a);}
 @Transactional public AppointmentResponse reschedule(Long id,AppointmentRequest r){return reschedule(id,r,null);}
 @Transactional public AppointmentResponse reschedule(Long id,AppointmentRequest r,String authorization){Appointment a=find(id); validate(r,authorization); if(!r.endTime().isAfter(r.startTime()))throw bad("End time must be after start time"); if(repository.hasActiveBooking(r.practitionerId(),r.appointmentDate(),r.startTime(),r.endTime()) && !(a.getPractitionerId().equals(r.practitionerId())&&a.getAppointmentDate().equals(r.appointmentDate())&&a.getStartTime().equals(r.startTime()))) throw conflict("This slot is already booked"); apply(a,r); a.setStatus(AppointmentStatus.PENDING); return map(a);}
 private void validate(AppointmentRequest r,String authorization){boolean patientExists=authorization==null?remote.exists("patient-service",r.patientId()):remote.exists("patient-service",r.patientId(),authorization);boolean practitionerExists=authorization==null?remote.exists("practitioner-service",r.practitionerId()):remote.exists("practitioner-service",r.practitionerId(),authorization);if(!patientExists)throw bad("Patient does not exist");if(!practitionerExists)throw bad("Practitioner does not exist");}
 private Appointment find(Long id){return repository.findById(id).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Appointment not found"));} private void apply(Appointment a,AppointmentRequest r){a.setPatientId(r.patientId());a.setPractitionerId(r.practitionerId());a.setAppointmentDate(r.appointmentDate());a.setStartTime(r.startTime());a.setEndTime(r.endTime());a.setConsultationType(r.consultationType());a.setReason(r.reason());a.setMeetingLink(r.meetingLink());} private AppointmentResponse map(Appointment a){return new AppointmentResponse(a.getId(),a.getPatientId(),a.getPractitionerId(),a.getAppointmentDate(),a.getStartTime(),a.getEndTime(),a.getConsultationType(),a.getStatus(),a.getReason(),a.getMeetingLink(),a.getConsultationDetails());} private ResponseStatusException bad(String m){return new ResponseStatusException(HttpStatus.BAD_REQUEST,m);}private ResponseStatusException conflict(String m){return new ResponseStatusException(HttpStatus.CONFLICT,m);}
}

package com.telemedicine.appointment.entity;

import jakarta.persistence.*;
import java.time.*;

@Entity @Table(name = "appointments", uniqueConstraints = @UniqueConstraint(name="uq_practitioner_booking", columnNames={"practitioner_id","appointment_date","start_time"}))
public class Appointment {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @Column(name="patient_id",nullable=false) private Long patientId;
 @Column(name="practitioner_id",nullable=false) private Long practitionerId;
 @Column(name="appointment_date",nullable=false) private LocalDate appointmentDate;
 @Column(name="start_time",nullable=false) private LocalTime startTime;
 @Column(name="end_time",nullable=false) private LocalTime endTime;
 @Enumerated(EnumType.STRING) @Column(nullable=false) private ConsultationType consultationType;
 @Enumerated(EnumType.STRING) @Column(nullable=false) private AppointmentStatus status;
 private String reason; @Column(name="meeting_link") private String meetingLink;
 @Column(name="consultation_details",length=4000) private String consultationDetails;
 @Column(name="created_at",updatable=false) private LocalDateTime createdAt;
 @Column(name="updated_at") private LocalDateTime updatedAt;
 @PrePersist void created(){ createdAt=updatedAt=LocalDateTime.now(); if(status==null) status=AppointmentStatus.PENDING; }
 @PreUpdate void updated(){updatedAt=LocalDateTime.now();}
 public enum AppointmentStatus { PENDING, CONFIRMED, CANCELLED, COMPLETED, REJECTED }
 public enum ConsultationType { ONLINE, IN_PERSON }
 public Long getId(){return id;} public void setId(Long v){id=v;}
 public Long getPatientId(){return patientId;} public void setPatientId(Long v){patientId=v;}
 public Long getPractitionerId(){return practitionerId;} public void setPractitionerId(Long v){practitionerId=v;}
 public LocalDate getAppointmentDate(){return appointmentDate;} public void setAppointmentDate(LocalDate v){appointmentDate=v;}
 public LocalTime getStartTime(){return startTime;} public void setStartTime(LocalTime v){startTime=v;}
 public LocalTime getEndTime(){return endTime;} public void setEndTime(LocalTime v){endTime=v;}
 public ConsultationType getConsultationType(){return consultationType;} public void setConsultationType(ConsultationType v){consultationType=v;}
 public AppointmentStatus getStatus(){return status;} public void setStatus(AppointmentStatus v){status=v;}
 public String getReason(){return reason;} public void setReason(String v){reason=v;}
 public String getMeetingLink(){return meetingLink;} public void setMeetingLink(String v){meetingLink=v;}
 public String getConsultationDetails(){return consultationDetails;} public void setConsultationDetails(String v){consultationDetails=v;}
 public LocalDateTime getCreatedAt(){return createdAt;} public LocalDateTime getUpdatedAt(){return updatedAt;}
}

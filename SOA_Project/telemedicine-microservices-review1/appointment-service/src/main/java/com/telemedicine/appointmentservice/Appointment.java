package com.telemedicine.appointmentservice;
import jakarta.persistence.*;
@Entity @Table(name="appointments")
public class Appointment {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 private Long patientId;
 private Long practitionerId;
 private String appointmentDate;
 private String appointmentTime;
 private String status;
 private String patientEmail;
 private boolean reminderSent;
 public Long getId(){return id;} public void setId(Long v){id=v;}
 public Long getPatientId(){return patientId;} public void setPatientId(Long v){patientId=v;}
 public Long getPractitionerId(){return practitionerId;} public void setPractitionerId(Long v){practitionerId=v;}
 public String getAppointmentDate(){return appointmentDate;} public void setAppointmentDate(String v){appointmentDate=v;}
 public String getAppointmentTime(){return appointmentTime;} public void setAppointmentTime(String v){appointmentTime=v;}
 public String getStatus(){return status;} public void setStatus(String v){status=v;}
 public String getPatientEmail(){return patientEmail;} public void setPatientEmail(String v){patientEmail=v;}
 public boolean isReminderSent(){return reminderSent;} public void setReminderSent(boolean v){reminderSent=v;}
}

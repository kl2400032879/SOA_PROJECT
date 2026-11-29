package com.telemedicine.consultationservice;
import jakarta.persistence.*;
@Entity @Table(name="consultations")
public class Consultation {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 private Long appointmentId;
 private String meetingLink;
 private String startTime;
 private String endTime;
 private String status;
 private String notes;
 public Long getId(){return id;} public void setId(Long v){id=v;}
 public Long getAppointmentId(){return appointmentId;} public void setAppointmentId(Long v){appointmentId=v;}
 public String getMeetingLink(){return meetingLink;} public void setMeetingLink(String v){meetingLink=v;}
 public String getStartTime(){return startTime;} public void setStartTime(String v){startTime=v;}
 public String getEndTime(){return endTime;} public void setEndTime(String v){endTime=v;}
 public String getStatus(){return status;} public void setStatus(String v){status=v;}
 public String getNotes(){return notes;} public void setNotes(String v){notes=v;}
}

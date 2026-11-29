package com.telemedicine.practitionerservice;
import jakarta.persistence.*;
@Entity @Table(name="practitioners")
public class Practitioner {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 private Long userId;
 private String name;
 private String specialization;
 private Integer experienceYears;
 private Long vendorId;
 private String availability;
 public Long getId(){return id;} public void setId(Long v){id=v;}
 public Long getUserId(){return userId;} public void setUserId(Long v){userId=v;}
 public String getName(){return name;} public void setName(String v){name=v;}
 public String getSpecialization(){return specialization;} public void setSpecialization(String v){specialization=v;}
 public Integer getExperienceYears(){return experienceYears;} public void setExperienceYears(Integer v){experienceYears=v;}
 public Long getVendorId(){return vendorId;} public void setVendorId(Long v){vendorId=v;}
 public String getAvailability(){return availability;} public void setAvailability(String v){availability=v;}
}

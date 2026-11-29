package com.telemedicine.patient.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;

public class PatientResponse {
    private Long id;
    private String fullName;
    private String email;
    private String phone;
    private LocalDate dateOfBirth;
    private String gender;
    private String address;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    public PatientResponse() { }
    public Long getId(){return id;} public String getFullName(){return fullName;} public String getEmail(){return email;} public String getPhone(){return phone;} public LocalDate getDateOfBirth(){return dateOfBirth;} public String getGender(){return gender;} public String getAddress(){return address;} public LocalDateTime getCreatedAt(){return createdAt;} public LocalDateTime getUpdatedAt(){return updatedAt;}
    public static Builder builder(){return new Builder();}
    public static class Builder { private final PatientResponse value=new PatientResponse(); public Builder id(Long v){value.id=v;return this;} public Builder fullName(String v){value.fullName=v;return this;} public Builder email(String v){value.email=v;return this;} public Builder phone(String v){value.phone=v;return this;} public Builder dateOfBirth(LocalDate v){value.dateOfBirth=v;return this;} public Builder gender(String v){value.gender=v;return this;} public Builder address(String v){value.address=v;return this;} public Builder createdAt(LocalDateTime v){value.createdAt=v;return this;} public Builder updatedAt(LocalDateTime v){value.updatedAt=v;return this;} public PatientResponse build(){return value;} }
}

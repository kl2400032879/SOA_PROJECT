package com.telemedicine.patient.dto;

import jakarta.validation.constraints.*;
import java.time.LocalDate;

public class PatientRequest {
    @NotBlank @Size(min = 2, max = 100) private String fullName;
    @NotBlank @Email private String email;
    @NotBlank private String phone;
    private LocalDate dateOfBirth;
    private String gender, address, password;
    public PatientRequest() { }
    public PatientRequest(String fullName, String email, String phone, LocalDate dateOfBirth, String gender, String address, String password) { this.fullName=fullName; this.email=email; this.phone=phone; this.dateOfBirth=dateOfBirth; this.gender=gender; this.address=address; this.password=password; }
    public String getFullName(){return fullName;} public void setFullName(String v){fullName=v;} public String getEmail(){return email;} public void setEmail(String v){email=v;} public String getPhone(){return phone;} public void setPhone(String v){phone=v;} public LocalDate getDateOfBirth(){return dateOfBirth;} public void setDateOfBirth(LocalDate v){dateOfBirth=v;} public String getGender(){return gender;} public void setGender(String v){gender=v;} public String getAddress(){return address;} public void setAddress(String v){address=v;} public String getPassword(){return password;} public void setPassword(String v){password=v;}
    public static Builder builder(){return new Builder();}
    public static class Builder { private final PatientRequest value=new PatientRequest(); public Builder fullName(String v){value.fullName=v;return this;} public Builder email(String v){value.email=v;return this;} public Builder phone(String v){value.phone=v;return this;} public Builder dateOfBirth(LocalDate v){value.dateOfBirth=v;return this;} public Builder gender(String v){value.gender=v;return this;} public Builder address(String v){value.address=v;return this;} public Builder password(String v){value.password=v;return this;} public PatientRequest build(){return value;} }
}

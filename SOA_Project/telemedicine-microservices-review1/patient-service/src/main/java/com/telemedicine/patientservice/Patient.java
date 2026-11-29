package com.telemedicine.patientservice;
import jakarta.persistence.*;
@Entity @Table(name="patients")
public class Patient {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 private Long userId;
 private String name;
 private Integer age;
 private String gender;
 private String phone;
 private String address;
 public Long getId(){return id;} public void setId(Long v){id=v;}
 public Long getUserId(){return userId;} public void setUserId(Long v){userId=v;}
 public String getName(){return name;} public void setName(String v){name=v;}
 public Integer getAge(){return age;} public void setAge(Integer v){age=v;}
 public String getGender(){return gender;} public void setGender(String v){gender=v;}
 public String getPhone(){return phone;} public void setPhone(String v){phone=v;}
 public String getAddress(){return address;} public void setAddress(String v){address=v;}
}

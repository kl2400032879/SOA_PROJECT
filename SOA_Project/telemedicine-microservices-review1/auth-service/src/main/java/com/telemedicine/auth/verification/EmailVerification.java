package com.telemedicine.auth.verification;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.time.LocalDateTime;

@Entity
@Table(name = "auth_email_verifications", indexes = {
        @Index(name = "idx_auth_verification_email_purpose", columnList = "email,purpose,consumed")
})
public class EmailVerification {
    public enum Purpose { REGISTRATION, PASSWORD_RESET }

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, length = 254)
    private String email;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 32)
    private Purpose purpose;
    @Column(nullable = false, length = 100)
    private String codeHash;
    @Column(nullable = false)
    private LocalDateTime createdAt;
    @Column(nullable = false)
    private LocalDateTime expiresAt;
    @Column(nullable = false)
    private int attempts;
    @Column(nullable = false)
    private boolean consumed;

    // Pending registration data. Password is BCrypt-hashed before it is persisted.
    @Column(length = 120) private String name;
    @Column(length = 100) private String passwordHash;
    private Integer age;
    @Column(length = 32) private String gender;
    @Column(length = 32) private String phone;
    @Column(length = 500) private String address;

    @PrePersist void beforeInsert() { if (createdAt == null) createdAt = LocalDateTime.now(); }
    public Long getId() { return id; }
    public String getEmail() { return email; }
    public void setEmail(String value) { email = value; }
    public Purpose getPurpose() { return purpose; }
    public void setPurpose(Purpose value) { purpose = value; }
    public String getCodeHash() { return codeHash; }
    public void setCodeHash(String value) { codeHash = value; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getExpiresAt() { return expiresAt; }
    public void setExpiresAt(LocalDateTime value) { expiresAt = value; }
    public int getAttempts() { return attempts; }
    public void setAttempts(int value) { attempts = value; }
    public boolean isConsumed() { return consumed; }
    public void setConsumed(boolean value) { consumed = value; }
    public String getName() { return name; }
    public void setName(String value) { name = value; }
    public String getPasswordHash() { return passwordHash; }
    public void setPasswordHash(String value) { passwordHash = value; }
    public Integer getAge() { return age; }
    public void setAge(Integer value) { age = value; }
    public String getGender() { return gender; }
    public void setGender(String value) { gender = value; }
    public String getPhone() { return phone; }
    public void setPhone(String value) { phone = value; }
    public String getAddress() { return address; }
    public void setAddress(String value) { address = value; }
}

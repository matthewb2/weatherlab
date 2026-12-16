package com.weatherlab.board.user.entity;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.persistence.*;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

@Entity
@Table(name = "users")
public class UserEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 255)
    private String email;

    @Column(name = "password_hash", length = 255)
    private String passwordHash;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(nullable = false, length = 20)
    private String type = "user";

    @Column(name = "login_type", length = 30)
    private String loginType = "email";

    @Column(length = 50)
    private String phone;

    @Column(length = 255)
    private String address;

    @Column(length = 500)
    private String image;

    @Column(columnDefinition = "TEXT")
    private String extraJson;

    @Column(name = "created_at_utc", nullable = false, updatable = false)
    private Instant createdAtUtc;

    @Column(name = "updated_at_utc", nullable = false)
    private Instant updatedAtUtc;

    @Column(nullable = false)
    private int notifications = 0;

    @Transient
    private static final ObjectMapper MAPPER = new ObjectMapper();

    @PrePersist
    protected void onCreate() {
        Instant now = Instant.now();
        createdAtUtc = now;
        updatedAtUtc = now;
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAtUtc = Instant.now();
    }

    public Map<String, Object> getExtra() {
        if (extraJson == null || extraJson.isBlank()) return new LinkedHashMap<>();
        try {
            return MAPPER.readValue(extraJson, new TypeReference<Map<String, Object>>() {});
        } catch (Exception e) {
            return new LinkedHashMap<>();
        }
    }

    public void setExtra(Map<String, Object> extra) {
        if (extra == null) {
            this.extraJson = null;
            return;
        }
        try {
            this.extraJson = MAPPER.writeValueAsString(extra);
        } catch (Exception e) {
            this.extraJson = "{}";
        }
    }

    public Long getId() { return id; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getPasswordHash() { return passwordHash; }
    public void setPasswordHash(String passwordHash) { this.passwordHash = passwordHash; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getType() { return type; }
    public void setType(String type) { this.type = type; }
    public String getLoginType() { return loginType; }
    public void setLoginType(String loginType) { this.loginType = loginType; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }
    public String getImage() { return image; }
    public void setImage(String image) { this.image = image; }
    public Instant getCreatedAtUtc() { return createdAtUtc; }
    public Instant getUpdatedAtUtc() { return updatedAtUtc; }
    public int getNotifications() { return notifications; }
    public void setNotifications(int notifications) { this.notifications = notifications; }
}
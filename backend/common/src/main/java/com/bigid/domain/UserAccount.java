package com.bigid.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "users")
public class UserAccount {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 32)
    private String username;

    @Column(name = "password_hash", nullable = false, length = 100)
    private String passwordHash;

    private String email;
    private String location;
    private String country;
    private Double longitude;
    private Double latitude;

    @Column(name = "user_type", nullable = false)
    private String userType = "USER";

    @Column(name = "avatar_path")
    private String avatarPath;

    @Column(name = "date_of_birth")
    private LocalDate dateOfBirth;

    @Column(name = "last_login_at")
    private Instant lastLoginAt;

    @Column(name = "last_logout_at")
    private Instant lastLogoutAt;

    @Column(name = "notification_count", nullable = false)
    private int notificationCount;

    @Column(name = "push_available", nullable = false)
    private int pushAvailable = 3;

    @Column(name = "push_reset_on")
    private LocalDate pushResetOn;

    @Column(name = "email_verified", nullable = false)
    private boolean emailVerified;

    @Column(name = "onboarding_complete", nullable = false)
    private boolean onboardingComplete;

    @Column(name = "nearby_alerts", nullable = false)
    private boolean nearbyAlerts = true;

    @Column(name = "nearby_radius_km", nullable = false)
    private int nearbyRadiusKm = 25;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    public Long getId() { return id; }
    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    public String getPasswordHash() { return passwordHash; }
    public void setPasswordHash(String passwordHash) { this.passwordHash = passwordHash; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getLocation() { return location; }
    public void setLocation(String location) { this.location = location; }
    public String getCountry() { return country; }
    public void setCountry(String country) { this.country = country; }
    public Double getLongitude() { return longitude; }
    public void setLongitude(Double longitude) { this.longitude = longitude; }
    public Double getLatitude() { return latitude; }
    public void setLatitude(Double latitude) { this.latitude = latitude; }
    public String getUserType() { return userType; }
    public void setUserType(String userType) { this.userType = userType; }
    public String getAvatarPath() { return avatarPath; }
    public void setAvatarPath(String avatarPath) { this.avatarPath = avatarPath; }
    public LocalDate getDateOfBirth() { return dateOfBirth; }
    public void setDateOfBirth(LocalDate dateOfBirth) { this.dateOfBirth = dateOfBirth; }
    public Instant getLastLoginAt() { return lastLoginAt; }
    public void setLastLoginAt(Instant lastLoginAt) { this.lastLoginAt = lastLoginAt; }
    public Instant getLastLogoutAt() { return lastLogoutAt; }
    public void setLastLogoutAt(Instant lastLogoutAt) { this.lastLogoutAt = lastLogoutAt; }
    public int getNotificationCount() { return notificationCount; }
    public void setNotificationCount(int notificationCount) { this.notificationCount = notificationCount; }
    public int getPushAvailable() { return pushAvailable; }
    public void setPushAvailable(int pushAvailable) { this.pushAvailable = pushAvailable; }
    public LocalDate getPushResetOn() { return pushResetOn; }
    public void setPushResetOn(LocalDate pushResetOn) { this.pushResetOn = pushResetOn; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
    public boolean isEmailVerified() { return emailVerified; }
    public void setEmailVerified(boolean emailVerified) { this.emailVerified = emailVerified; }
    public boolean isOnboardingComplete() { return onboardingComplete; }
    public void setOnboardingComplete(boolean onboardingComplete) { this.onboardingComplete = onboardingComplete; }
    public boolean isNearbyAlerts() { return nearbyAlerts; }
    public void setNearbyAlerts(boolean nearbyAlerts) { this.nearbyAlerts = nearbyAlerts; }
    public int getNearbyRadiusKm() { return nearbyRadiusKm; }
    public void setNearbyRadiusKm(int nearbyRadiusKm) { this.nearbyRadiusKm = nearbyRadiusKm; }
}

package com.Finverse.Audit.Entity;

import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
public class AuditLog {


    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long userId;

    @Column(nullable = false)
    private String action;

    private String description;

    private String referenceNumber;

    @Column(nullable = false)
    private LocalDateTime createdAt;


    public AuditLog() {
    }


    public AuditLog( Long userId, String action, String description, String referenceNumber, LocalDateTime createdAt) {

        this.userId = userId;
        this.action = action;
        this.description = description;
        this.referenceNumber = referenceNumber;
        this.createdAt = createdAt;
    }


    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public String getAction() {
        return action;
    }

    public void setAction(String action) {
        this.action = action;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getReferenceNumber() {
        return referenceNumber;
    }

    public void setReferenceNumber(String referenceNumber) {
        this.referenceNumber = referenceNumber;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}

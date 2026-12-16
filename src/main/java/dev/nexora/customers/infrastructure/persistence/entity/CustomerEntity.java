package dev.nexora.customers.infrastructure.persistence.entity;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.annotations.UpdateTimestamp;
import org.hibernate.type.SqlTypes;
import org.springframework.data.domain.Persistable;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PostLoad;
import jakarta.persistence.PostPersist;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;

@Entity
@Table(name = "customer")
public class CustomerEntity implements Persistable<UUID> {

    @Id
    private UUID id;

    @Column(name = "keycloak_subject")
    private UUID keycloakSubject;

    @Column(name = "document_hash", nullable = false)
    private byte[] documentHash;

    @Column(name = "document_encrypted", nullable = false)
    private byte[] documentEncrypted;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "document_last_five", nullable = false, length = 5)
    private String documentLastFive;

    @Column(name = "full_name", nullable = false, length = 150)
    private String fullName;

    @Column(name = "birth_date", nullable = false)
    private LocalDate birthDate;

    @Column(nullable = false)
    private String email;

    @Column(length = 20)
    private String phone;

    @Column(nullable = false, length = 20)
    private String status;

    @Column(name = "monthly_income_cents", nullable = false)
    private long monthlyIncomeCents;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "monthly_income_currency", nullable = false, length = 3)
    private String monthlyIncomeCurrency;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Transient
    private boolean isNew;

    protected CustomerEntity() {
    }

    public CustomerEntity(UUID id, UUID keycloakSubject, byte[] documentHash, byte[] documentEncrypted,
            String documentLastFive, String fullName, LocalDate birthDate, String email, String phone,
            String status, long monthlyIncomeCents, String monthlyIncomeCurrency, Instant createdAt) {
        this.id = id;
        this.keycloakSubject = keycloakSubject;
        this.documentHash = documentHash;
        this.documentEncrypted = documentEncrypted;
        this.documentLastFive = documentLastFive;
        this.fullName = fullName;
        this.birthDate = birthDate;
        this.email = email;
        this.phone = phone;
        this.status = status;
        this.monthlyIncomeCents = monthlyIncomeCents;
        this.monthlyIncomeCurrency = monthlyIncomeCurrency;
        this.createdAt = createdAt;
        this.updatedAt = createdAt;
        this.isNew = true;
    }

    @PostLoad
    @PostPersist
    void markAsStored() {
        isNew = false;
    }

    @Override
    public UUID getId() {
        return id;
    }

    @Override
    public boolean isNew() {
        return isNew;
    }

    public UUID getKeycloakSubject() {
        return keycloakSubject;
    }

    public String getDocumentLastFive() {
        return documentLastFive;
    }

    public String getFullName() {
        return fullName;
    }

    public LocalDate getBirthDate() {
        return birthDate;
    }

    public String getEmail() {
        return email;
    }

    public String getPhone() {
        return phone;
    }

    public String getStatus() {
        return status;
    }

    public long getMonthlyIncomeCents() {
        return monthlyIncomeCents;
    }

    public String getMonthlyIncomeCurrency() {
        return monthlyIncomeCurrency;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}

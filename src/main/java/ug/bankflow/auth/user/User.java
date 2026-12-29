package ug.bankflow.auth.user;

import java.time.Instant;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;


@Entity
@Table(name = "users")
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "full_name", nullable = false, length = 120)
    private String fullName;

    @Column(nullable = false, unique = true, length = 254)
    private String email;

    @Column(name = "password_hash", nullable = false, length = 100)
    private String passwordHash;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private Role role = Role.USER;

    @Column(nullable = false)
    private boolean enabled = true;

    @Column(name = "email_verified", nullable = false)
    private boolean emailVerified = false;

    // Profile photograph stored in Cloudflare R2.
// PostgreSQL stores the object key and metadata only.

@Column(name = "profile_photo_key", length = 500)
private String profilePhotoKey;

@Column(name = "profile_photo_content_type", length = 100)
private String profilePhotoContentType;

@Column(name = "profile_photo_size")
private Long profilePhotoSize;

@Column(name = "profile_photo_updated_at")
private Instant profilePhotoUpdatedAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "deleted_at")
    private Instant deletedAt;

    public User() {
    }

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) {
            createdAt = Instant.now();
        }
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    public Role getRole() {
        return role;
    }

    public void setRole(Role role) {
        this.role = role;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public boolean isEmailVerified() {
        return emailVerified;
    }

    public void setEmailVerified(boolean emailVerified) {
        this.emailVerified = emailVerified;
    }

    public String getProfilePhotoKey() {
    return profilePhotoKey;
}

public void setProfilePhotoKey(String profilePhotoKey) {
    this.profilePhotoKey = profilePhotoKey;
}

public String getProfilePhotoContentType() {
    return profilePhotoContentType;
}

public void setProfilePhotoContentType(String profilePhotoContentType) {
    this.profilePhotoContentType = profilePhotoContentType;
}

public Long getProfilePhotoSize() {
    return profilePhotoSize;
}

public void setProfilePhotoSize(Long profilePhotoSize) {
    this.profilePhotoSize = profilePhotoSize;
}

public Instant getProfilePhotoUpdatedAt() {
    return profilePhotoUpdatedAt;
}

public void setProfilePhotoUpdatedAt(Instant profilePhotoUpdatedAt) {
    this.profilePhotoUpdatedAt = profilePhotoUpdatedAt;
}

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }

    public Instant getDeletedAt() {
        return deletedAt;
    }

    public void setDeletedAt(Instant deletedAt) {
        this.deletedAt = deletedAt;
    }

    public boolean isDeleted() {
        return deletedAt != null;
    }
}

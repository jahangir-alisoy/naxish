package az.naxish.user.domain;

import az.naxish.common.domain.AbstractEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "users")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Getter
public class User extends AbstractEntity {

    @Column(nullable = false)
    private String email;

    @Column(name = "email_canonical", nullable = false)
    private String emailCanonical;

    private String username;

    @Column(name = "first_name")
    private String firstName;

    @Column(name = "last_name")
    private String lastName;

    private String phone;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private UserStatus status;

    @Column(name = "avatar_file_id")
    private UUID avatarFileId;

    @Column(name = "referral_code", nullable = false)
    private String referralCode;

    @Column(name = "registration_ip_hash")
    private String registrationIpHash;

    @Column(name = "email_verified_at")
    private Instant emailVerifiedAt;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Version
    private long version;

    public static User register(String email, String referralCode, String registrationIpHash, Instant now) {
        User user = new User();
        user.email = email;
        user.emailCanonical = EmailAddresses.canonical(email);
        user.referralCode = referralCode;
        user.registrationIpHash = registrationIpHash;
        user.status = UserStatus.PROFILE_INCOMPLETE;
        user.createdAt = now;
        user.updatedAt = now;
        return user;
    }

    public static User registerUnverified(String email, String referralCode, String registrationIpHash, String firstName,
                                          String lastName, String username, Instant now) {
        User user = register(email, referralCode, registrationIpHash, now);
        user.completeProfile(firstName, lastName, username, now);
        return user;
    }

    public boolean markEmailVerified(Instant now) {
        if (emailVerifiedAt != null) {
            return false;
        }
        emailVerifiedAt = now;
        updatedAt = now;
        return true;
    }

    public boolean isEmailVerified() {
        return emailVerifiedAt != null;
    }

    public void completeProfile(String firstName, String lastName, String username, Instant now) {
        this.firstName = firstName;
        this.lastName = lastName;
        this.username = username;
        this.status = UserStatus.ACTIVE;
        this.updatedAt = now;
    }

    public void updateProfile(String firstName, String lastName, String username, String phone, Instant now) {
        this.firstName = firstName;
        this.lastName = lastName;
        this.username = username;
        this.phone = phone;
        this.updatedAt = now;
    }

    public void changeEmail(String newEmail, Instant now) {
        this.email = newEmail;
        this.emailCanonical = EmailAddresses.canonical(newEmail);
        this.updatedAt = now;
    }

    public void changeAvatar(UUID fileId, Instant now) {
        this.avatarFileId = fileId;
        this.updatedAt = now;
    }

    public boolean isActive() {
        return status == UserStatus.ACTIVE;
    }

    public String shortName() {
        if (firstName == null || firstName.isBlank()) {
            return null;
        }
        return lastName == null || lastName.isBlank() ? firstName.strip() : firstName.strip() + " " + lastName.strip().charAt(0) + ".";
    }
}

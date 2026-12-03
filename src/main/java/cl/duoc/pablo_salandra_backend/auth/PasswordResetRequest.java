package cl.duoc.pablo_salandra_backend.auth;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "password_reset_requests")
public class PasswordResetRequest {
    @Id
    private String tokenHash;
    private Long userId;
    private long createdAt;
    private long expiresAt;
    private Long usedAt;

    protected PasswordResetRequest() {}

    public PasswordResetRequest(String tokenHash, Long userId, long now, long expiresAt) {
        this.tokenHash = tokenHash;
        this.userId = userId;
        this.createdAt = now;
        this.expiresAt = expiresAt;
    }

    public Long getUserId() { return userId; }
    public long getExpiresAt() { return expiresAt; }
    public Long getUsedAt() { return usedAt; }
    public void use(long now) { usedAt = now; }
}

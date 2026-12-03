package cl.duoc.pablo_salandra_backend.auth;

public interface RecoveryMailbox {
    void ensureAvailable();
    void send(String email, String token);
}

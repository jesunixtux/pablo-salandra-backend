package cl.duoc.pablo_salandra_backend.auth;

import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

@Component
@Profile("!dev & !test")
public class UnavailableRecoveryMailbox implements RecoveryMailbox {
    @Override public void ensureAvailable() {
        throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
            "Password recovery requires a configured mail transport");
    }
    @Override public void send(String email, String token) { ensureAvailable(); }
}

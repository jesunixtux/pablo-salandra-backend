package cl.duoc.pablo_salandra_backend.auth;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final AuthService service;
    private final CurrentUser current;

    public AuthController(AuthService service, CurrentUser current) {
        this.service = service;
        this.current = current;
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public AuthResponse register(@Valid @RequestBody RegisterInput input) {
        return service.register(input);
    }

    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody LoginInput input) {
        return service.login(input);
    }

    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void logout(@RequestHeader(value = "Authorization", required = false) String authorization) {
        current.get();
        service.logout(authorization != null && authorization.startsWith("Bearer ")
            ? authorization.substring(7) : null);
    }

    @GetMapping("/me")
    public UserDto me() {
        return service.identity(current.get());
    }

    @PutMapping("/me")
    public UserDto updateMe(@Valid @RequestBody ProfileInput input) {
        return service.updateProfile(current.get(), input.name());
    }

    @PostMapping("/password-reset/request")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void requestReset(@Valid @RequestBody ResetRequestInput input) {
        service.requestPasswordReset(input.email());
    }

    @PostMapping("/password-reset/confirm")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void confirmReset(@Valid @RequestBody ResetConfirmInput input) {
        service.resetPassword(input.token(), input.password());
    }

    public record ProfileInput(@NotBlank @Size(max = 255) String name) {}
    public record ResetRequestInput(@NotBlank @Email String email) {}
    public record ResetConfirmInput(@NotBlank String token,
        @NotBlank @Size(min = 8, max = 100) String password) {}
}

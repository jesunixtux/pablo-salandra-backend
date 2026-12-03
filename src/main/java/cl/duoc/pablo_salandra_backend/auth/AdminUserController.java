package cl.duoc.pablo_salandra_backend.auth;

import java.util.Comparator;
import java.util.List;
import java.util.Set;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/admin/users")
public class AdminUserController {
    private static final Set<String> ROLES = Set.of("STUDENT", "TEACHER", "COORDINATOR", "ADMIN");
    private final CurrentUser current;
    private final UserRepository users;
    private final TeacherAssignmentRepository assignments;
    private final UserSessionRepository sessions;
    private final PasswordEncoder passwords;
    private final AuthService auth;

    public AdminUserController(CurrentUser current, UserRepository users,
            TeacherAssignmentRepository assignments, UserSessionRepository sessions,
            PasswordEncoder passwords, AuthService auth) {
        this.current = current;
        this.users = users;
        this.assignments = assignments;
        this.sessions = sessions;
        this.passwords = passwords;
        this.auth = auth;
    }

    @GetMapping
    public List<UserDto> list() {
        current.require("ADMIN");
        return users.findAll().stream().sorted(Comparator.comparing(UserEntity::getEmail))
            .map(auth::identity).toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public UserDto create(@Valid @RequestBody CreateUserInput input) {
        current.require("ADMIN");
        if (!ROLES.contains(input.role()))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid role");
        String email = input.email().trim().toLowerCase();
        if (users.findByEmailIgnoreCase(email).isPresent())
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Email already registered");
        List<AssignmentInput> scoped = input.assignments() == null ? List.of() : input.assignments();
        if ("STUDENT".equals(input.role())) {
            if (!SchoolCatalog.COURSES.contains(input.course()) || !scoped.isEmpty())
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid student course");
        } else if ("TEACHER".equals(input.role())) {
            if (input.course() != null || scoped.isEmpty() || scoped.stream().anyMatch(a ->
                    !SchoolCatalog.COURSES.contains(a.course()) || !SchoolCatalog.SUBJECTS.contains(a.subject())))
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Teacher assignments required");
        } else if (input.course() != null || !scoped.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Role has no course assignments");
        }
        UserEntity created = users.save(new UserEntity(input.name().trim(), email,
            passwords.encode(input.password()), input.role(), input.course()));
        scoped.stream().distinct().forEach(a -> assignments.save(
            new TeacherAssignmentEntity(created.getId(), a.course(), a.subject())));
        return auth.identity(created);
    }

    @PutMapping("/{id}/active")
    @Transactional
    public UserDto setActive(@PathVariable long id, @Valid @RequestBody ActiveInput input) {
        UserEntity admin = current.require("ADMIN");
        if (admin.getId() == id && !input.active())
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Cannot deactivate own account");
        UserEntity target = users.findLockedById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        target.setActive(input.active());
        if (!input.active()) sessions.findByUserId(id).forEach(s -> s.revoke(System.currentTimeMillis()));
        return auth.identity(target);
    }

    public record AssignmentInput(@NotBlank String course, @NotBlank String subject) {}
    public record CreateUserInput(@NotBlank @Size(max = 255) String name,
        @NotBlank @Email @Size(max = 255) String email,
        @NotBlank @Size(min = 8, max = 100) String password,
        @NotBlank String role, String course, List<@Valid AssignmentInput> assignments) {}
    public record ActiveInput(@NotNull Boolean active) {}
}

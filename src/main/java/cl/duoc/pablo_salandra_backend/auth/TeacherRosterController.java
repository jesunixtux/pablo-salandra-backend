package cl.duoc.pablo_salandra_backend.auth;

import java.util.Comparator;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Alumnos activos de los cursos realmente asignados al docente autenticado. */
@RestController
@RequestMapping("/api/teacher/students")
public class TeacherRosterController {
    private final CurrentUser current;
    private final TeacherAssignmentRepository assignments;
    private final UserRepository users;
    private final AuthService auth;

    public TeacherRosterController(CurrentUser current, TeacherAssignmentRepository assignments,
            UserRepository users, AuthService auth) {
        this.current = current;
        this.assignments = assignments;
        this.users = users;
        this.auth = auth;
    }

    @GetMapping
    public List<UserDto> list() {
        UserEntity teacher = current.require("TEACHER");
        return assignments.findByTeacherId(teacher.getId()).stream()
            .map(TeacherAssignmentEntity::getCourse).distinct()
            .flatMap(course -> users.findByRoleAndCourseAndActiveTrue("STUDENT", course).stream())
            .sorted(Comparator.comparing(UserEntity::getName))
            .map(auth::identity).toList();
    }
}

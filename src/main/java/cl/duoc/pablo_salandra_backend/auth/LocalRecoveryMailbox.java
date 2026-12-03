package cl.duoc.pablo_salandra_backend.auth;

import java.io.IOException;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.nio.file.attribute.PosixFilePermissions;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Component
@Profile({"dev", "test"})
public class LocalRecoveryMailbox implements RecoveryMailbox {
    private final Path directory;

    public LocalRecoveryMailbox(@Value("${app.recovery.mailbox-dir}") String directory) {
        this.directory = Path.of(directory).toAbsolutePath().normalize();
    }

    @Override public void ensureAvailable() {}

    @Override
    public void send(String email, String token) {
        try {
            Files.createDirectories(directory);
            try {
                Files.setPosixFilePermissions(directory, PosixFilePermissions.fromString("rwx------"));
            } catch (UnsupportedOperationException ignored) {
                // El buzón de desarrollo también funciona en sistemas sin permisos POSIX.
            }
            Path message = directory.resolve(AuthService.hash(email) + ".txt");
            try {
                Files.createFile(message,
                    PosixFilePermissions.asFileAttribute(PosixFilePermissions.fromString("rw-------")));
            } catch (FileAlreadyExistsException ignored) {
                // Una segunda solicitud reemplaza solo el código de esta misma cuenta.
            } catch (UnsupportedOperationException ignored) {
                try { Files.createFile(message); }
                catch (FileAlreadyExistsException alreadyExists) { /* Reutilizar el archivo local. */ }
            }
            if (Files.isSymbolicLink(message)) throw new IOException("El buzón no admite enlaces simbólicos");
            try {
                Files.setPosixFilePermissions(message, PosixFilePermissions.fromString("rw-------"));
            } catch (UnsupportedOperationException ignored) {
                // Los sistemas sin POSIX aplican sus permisos predeterminados.
            }
            Files.writeString(message, "Cuenta: " + email + "\nCódigo: " + token +
                "\nVálido por 15 minutos.\n", StandardOpenOption.TRUNCATE_EXISTING);
        } catch (IOException e) {
            throw new IllegalStateException("No se pudo escribir el buzón local de desarrollo", e);
        }
    }
}

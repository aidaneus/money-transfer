package ru.netology.transfer;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import java.io.*;
import java.nio.file.*;
import java.time.Instant;

@Component
class Journal {
    private final Path file;

    Journal(@Value("${transfer.log}") String path) {
        file = Path.of(path).toAbsolutePath();
    }

    void write(Operation op, String status) {
        String line = "%s id=%s from=****%s to=****%s amount=%d fee=%d status=%s%n"
                .formatted(Instant.now(), op.id(), op.from().substring(12),
                        op.to().substring(12), op.value(), op.fee(), status);
        try {
            Files.createDirectories(file.getParent());
            Files.writeString(file, line, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}

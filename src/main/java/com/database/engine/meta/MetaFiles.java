package com.database.engine.meta;

import java.io.BufferedWriter;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;

/** Shared read/write helpers for the small metadata files. */
final class MetaFiles {

    private MetaFiles() {
    }

    /** All non-blank lines, without line terminators. */
    static List<String> readLines(File file) throws IOException {
        List<String> result = new ArrayList<>();
        if (!file.exists()) {
            return result;
        }
        for (String line : Files.readAllLines(file.toPath(), StandardCharsets.UTF_8)) {
            if (!line.isBlank()) {
                result.add(line.strip());
            }
        }
        return result;
    }

    /**
     * Replaces the file with the given lines (each terminated by a line
     * break) via a temp file and an atomic move, so a failed write never
     * leaves a half-written metadata file behind.
     */
    static void writeLines(File file, List<String> lines) throws IOException {
        Path target = file.toPath().toAbsolutePath();
        Path temp = Files.createTempFile(target.getParent(), file.getName() + "-", ".tmp");
        try {
            try (BufferedWriter bw = Files.newBufferedWriter(temp, StandardCharsets.UTF_8)) {
                for (String line : lines) {
                    if (line.isBlank()) {
                        continue;
                    }
                    bw.write(line);
                    bw.newLine();
                }
            }
            try {
                Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(temp);
        }
    }
}

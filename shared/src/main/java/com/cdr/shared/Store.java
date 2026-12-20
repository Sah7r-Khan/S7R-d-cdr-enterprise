package com.cdr.shared;

import java.io.IOException;
import java.nio.file.*;
import java.util.*;

/** Append-only JSON-lines store shared by the services. */
public final class Store {
    private final Path file;

    public Store(Path file) { this.file = file; }

    public synchronized void append(CDR c) throws IOException {
        if (file.getParent() != null) Files.createDirectories(file.getParent());
        Files.writeString(file, Json.write(c.toMap()) + "\n",
                StandardOpenOption.CREATE, StandardOpenOption.APPEND);
    }

    public synchronized List<CDR> readAll() throws IOException {
        List<CDR> out = new ArrayList<>();
        if (!Files.exists(file)) return out;
        for (String line : Files.readAllLines(file)) {
            if (line.isBlank()) continue;
            try { out.add(CDR.fromMap(Json.parseFlat(line))); } catch (IllegalArgumentException ignored) { /* skip corrupt line */ }
        }
        return out;
    }

    public static Path fromEnv() { return Paths.get(System.getenv().getOrDefault("CDR_STORE", "data/cdr.jsonl")); }
}

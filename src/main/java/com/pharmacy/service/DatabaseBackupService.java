package com.pharmacy.service;

import com.pharmacy.database.DatabaseConnection;
import com.pharmacy.database.DatabaseInitializer;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.AtomicMoveNotSupportedException;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.stream.Stream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;

public class DatabaseBackupService {
    public void createBackup(Path destination) throws Exception {
        AccessControl.require("MANAGE_USERS");
        if (destination == null) throw new IllegalArgumentException("Choose a backup destination.");
        Path target = destination.toAbsolutePath().normalize();
        Path database = DatabaseConnection.getDatabasePath();
        if (target.equals(database))
            throw new IllegalArgumentException("The backup cannot overwrite the live database.");
        snapshotTo(target);
    }

    public void createStartupBackupIfNeeded() throws Exception {
        Path database = DatabaseConnection.getDatabasePath();
        if (!Files.isRegularFile(database) || Files.size(database) == 0) return;
        Path folder = Path.of("backups").toAbsolutePath().normalize();
        Files.createDirectories(folder);
        Path newest = null;
        try (Stream<Path> files = Files.list(folder)) {
            newest = files.filter(Files::isRegularFile)
                    .filter(p -> p.getFileName().toString().endsWith(".db"))
                    .max(Comparator.comparingLong(p -> p.toFile().lastModified())).orElse(null);
        }
        if (newest != null && Duration.between(Files.getLastModifiedTime(newest).toInstant(), Instant.now()).toHours() < 24)
            return;
        String stamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss"));
        snapshotTo(folder.resolve("pharmacy-auto-" + stamp + ".db"));
        try (Stream<Path> files = Files.list(folder)) {
            for (Path old : files.filter(Files::isRegularFile)
                    .filter(p -> p.getFileName().toString().endsWith(".db"))
                    .sorted(Comparator.comparingLong((Path p) -> p.toFile().lastModified()).reversed())
                    .skip(10).toList())
                Files.deleteIfExists(old);
        }
    }

    private void snapshotTo(Path target) throws Exception {
        Files.createDirectories(target.getParent());
        Files.deleteIfExists(target);
        String escaped = target.toString().replace("'", "''");
        try (Connection connection = DatabaseConnection.getConnection(); Statement statement = connection.createStatement()) {
            statement.execute("VACUUM INTO '" + escaped + "'");
        }
        verifyDatabase(target);
    }

    public void restoreBackup(Path source) throws Exception {
        AccessControl.require("MANAGE_USERS");
        if (source == null || !Files.isRegularFile(source))
            throw new IllegalArgumentException("Select an existing backup file.");
        Path backup = source.toAbsolutePath().normalize();
        Path database = DatabaseConnection.getDatabasePath();
        if (backup.equals(database))
            throw new IllegalArgumentException("Select a backup file, not the active database.");
        verifyDatabase(backup);
        if (Files.isRegularFile(database) && Files.size(database) > 0) {
            Path safetyCopy = Path.of("backups", "pre-restore-" +
                    LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss")) + ".db");
            snapshotTo(safetyCopy.toAbsolutePath().normalize());
        }
        Path temp = database.resolveSibling("pharmacy-restore.tmp");
        Files.copy(backup, temp, StandardCopyOption.REPLACE_EXISTING);
        try {
            verifyDatabase(temp);
            try {
                Files.move(temp, database, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException unsupported) {
                Files.move(temp, database, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (Exception ex) {
            Files.deleteIfExists(temp);
            throw ex;
        }
        DatabaseInitializer.initializeDatabase();
    }

    private void verifyDatabase(Path file) throws Exception {
        String url = "jdbc:sqlite:" + file.toAbsolutePath();
        try (Connection connection = DriverManager.getConnection(url);
             Statement statement = connection.createStatement();
             ResultSet result = statement.executeQuery("PRAGMA integrity_check")) {
            if (!result.next() || !"ok".equalsIgnoreCase(result.getString(1))) {
                throw new IOException("The selected SQLite file failed its integrity check.");
            }
        }
    }
}

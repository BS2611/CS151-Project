package cs151.model;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipException;
import java.util.zip.ZipFile;
import java.util.zip.ZipOutputStream;

/**
 * Backs up and restores everything the app stores: the goals database and the settings file. A backup is one
 * ZIP file with three entries ({@value #DB_ENTRY}, {@value #SETTINGS_ENTRY} and a small text note).
 *
 * <p>Restoring is careful: the database inside the ZIP is first copied to a temporary file and checked (it must
 * be a real SQLite database that passes the integrity check and has the four tables of the app); only then is
 * the current database replaced, after it was copied to a "before-restore" file next to it. Entries are looked up
 * by their exact name and never extracted by a name from the ZIP, so a damaged or hostile file cannot write
 * anywhere else.
 *
 * <p>The database is only read or replaced while no connection is open (the DAL opens one per operation).
 */
public final class BackupService {

    public static final String DB_ENTRY = "my-goal-tracker.db";
    public static final String SETTINGS_ENTRY = "settings.properties";
    public static final String INFO_ENTRY = "backup-info.txt";

    /** What a restore did. */
    public record RestoreResult(boolean settingsRestored, Path safetyCopy) {
    }

    private static final Set<String> REQUIRED_TABLES = Set.of("goals", "milestones", "tasks", "progress_entries");
    private static final long MAX_SETTINGS_BYTES = 64 * 1024;

    private BackupService() {
    }

    /**
     * Writes a backup ZIP.
     *
     * @param dbFile       the goals database (must exist)
     * @param settingsFile the settings file (left out of the backup if it does not exist yet)
     * @param target       the ZIP file to create (an existing file is replaced)
     * @throws PersistenceException if the database is missing or the ZIP cannot be written
     */
    public static void export(Path dbFile, Path settingsFile, Path target) {
        if (Files.notExists(dbFile)) {
            throw new PersistenceException("There is no database to back up yet.", null);
        }
        try (OutputStream file = Files.newOutputStream(target);
             ZipOutputStream zip = new ZipOutputStream(file)) {
            zip.putNextEntry(new ZipEntry(DB_ENTRY));
            Files.copy(dbFile, zip);
            zip.closeEntry();

            if (Files.exists(settingsFile)) {
                zip.putNextEntry(new ZipEntry(SETTINGS_ENTRY));
                Files.copy(settingsFile, zip);
                zip.closeEntry();
            }

            zip.putNextEntry(new ZipEntry(INFO_ENTRY));
            String note = "My Goal Tracker backup\nCreated: " + LocalDateTime.now().withNano(0) + "\n"
                    + "Contains the goals database and the settings. Restore it on the Settings page.\n";
            zip.write(note.getBytes(StandardCharsets.UTF_8));
            zip.closeEntry();
        } catch (IOException e) {
            try {
                Files.deleteIfExists(target);
            } catch (IOException ignored) {
                // nothing more can be done
            }
            throw new PersistenceException("The backup could not be written.", e);
        }
    }

    /**
     * Replaces the current database (and the settings, if the backup has them) with the content of a backup.
     *
     * @throws ValidationException  if the file is not a valid backup (nothing is changed)
     * @throws PersistenceException if the files cannot be read or written
     */
    public static RestoreResult restore(Path backup, Path dbFile, Path settingsFile) {
        Path checked = null;
        try {
            checked = Files.createTempFile("goal-tracker-restore", ".db");
            byte[] settings = null;
            try (ZipFile zip = new ZipFile(backup.toFile())) {
                ZipEntry dbEntry = zip.getEntry(DB_ENTRY);
                if (dbEntry == null || dbEntry.isDirectory()) {
                    throw notABackup();
                }
                try (InputStream in = zip.getInputStream(dbEntry)) {
                    Files.copy(in, checked, StandardCopyOption.REPLACE_EXISTING);
                }
                ZipEntry settingsEntry = zip.getEntry(SETTINGS_ENTRY);
                if (settingsEntry != null && !settingsEntry.isDirectory()) {
                    try (InputStream in = zip.getInputStream(settingsEntry)) {
                        settings = in.readNBytes((int) MAX_SETTINGS_BYTES + 1);
                    }
                    if (settings.length > MAX_SETTINGS_BYTES) {
                        throw notABackup();
                    }
                }
            } catch (ZipException e) {
                throw notABackup();
            }
            verifyDatabase(checked);

            // everything is fine: keep a copy of the current data, then replace it
            Path safety = null;
            if (dbFile.toAbsolutePath().getParent() != null) {
                Files.createDirectories(dbFile.toAbsolutePath().getParent());
            }
            if (Files.exists(dbFile)) {
                safety = dbFile.resolveSibling(dbFile.getFileName() + ".before-restore");
                Files.copy(dbFile, safety, StandardCopyOption.REPLACE_EXISTING);
            }
            Files.move(checked, dbFile, StandardCopyOption.REPLACE_EXISTING);
            checked = null;

            if (settings != null) {
                if (settingsFile.toAbsolutePath().getParent() != null) {
                    Files.createDirectories(settingsFile.toAbsolutePath().getParent());
                }
                Files.write(settingsFile, settings);
            }
            return new RestoreResult(settings != null, safety);
        } catch (IOException e) {
            throw new PersistenceException("The backup could not be restored.", e);
        } finally {
            if (checked != null) {
                try {
                    Files.deleteIfExists(checked);
                } catch (IOException ignored) {
                    // a temp file is left behind, nothing else
                }
            }
        }
    }

    /** Checks that the file is a SQLite database with the tables of the app and no damage. */
    private static void verifyDatabase(Path file) {
        try (Connection c = DriverManager.getConnection("jdbc:sqlite:" + file.toAbsolutePath());
             Statement s = c.createStatement()) {
            try (ResultSet check = s.executeQuery("PRAGMA integrity_check")) {
                if (!check.next() || !"ok".equalsIgnoreCase(check.getString(1))) {
                    throw notABackup();
                }
            }
            Set<String> tables = new HashSet<>();
            try (ResultSet names = s.executeQuery("SELECT name FROM sqlite_master WHERE type = 'table'")) {
                while (names.next()) {
                    tables.add(names.getString(1));
                }
            }
            if (!tables.containsAll(REQUIRED_TABLES)) {
                throw notABackup();
            }
        } catch (SQLException e) {
            throw notABackup();
        }
    }

    private static ValidationException notABackup() {
        return new ValidationException("This file is not a valid My Goal Tracker backup.");
    }
}

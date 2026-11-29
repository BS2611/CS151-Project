package cs151.model;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipOutputStream;

import static org.junit.jupiter.api.Assertions.*;

/** Tests of the backup ZIP: export, restore and the checks that protect the current data. */
class BackupServiceTest {

    @TempDir
    Path folder;

    private Path db() {
        return folder.resolve("data").resolve("my-goal-tracker.db");
    }

    private Path settings() {
        return folder.resolve("data").resolve("settings.properties");
    }

    private GoalPlanner planner() {
        return new GoalPlanner(new SqliteDAL(db()));
    }

    private Path makeBackup(String goalName) {
        GoalPlanner planner = planner();
        planner.createGoal(goalName, "", GoalCategory.OTHER, LocalDate.now().plusDays(10));
        AppSettings s = new AppSettings();
        s.setDisplayName("Backed Up");
        new SettingsStore(settings()).save(s);
        Path zip = folder.resolve("backup.zip");
        BackupService.export(db(), settings(), zip);
        return zip;
    }

    @Test
    void exportWritesTheDatabaseSettingsAndANote() throws IOException {
        Path zip = makeBackup("Goal A");
        try (ZipFile file = new ZipFile(zip.toFile())) {
            assertNotNull(file.getEntry(BackupService.DB_ENTRY));
            assertNotNull(file.getEntry(BackupService.SETTINGS_ENTRY));
            assertNotNull(file.getEntry(BackupService.INFO_ENTRY));
        }
    }

    @Test
    void exportWithoutSettingsFileLeavesThatEntryOut() throws IOException {
        planner(); // creates the database
        Path zip = folder.resolve("b.zip");
        BackupService.export(db(), settings(), zip);
        try (ZipFile file = new ZipFile(zip.toFile())) {
            assertNull(file.getEntry(BackupService.SETTINGS_ENTRY));
        }
    }

    @Test
    void exportWithoutADatabaseFails() {
        assertThrows(PersistenceException.class,
                () -> BackupService.export(db(), settings(), folder.resolve("x.zip")));
    }

    @Test
    void restoreBringsBackTheGoalsAndTheSettings() {
        Path zip = makeBackup("Goal A");

        // change things after the backup
        GoalPlanner planner = planner();
        planner.deleteGoal(planner.getAllGoals().get(0).getId());
        planner.createGoal("Goal B", "", GoalCategory.OTHER, LocalDate.now().plusDays(5));
        new SettingsStore(settings()).save(new AppSettings());

        BackupService.RestoreResult result = BackupService.restore(zip, db(), settings());

        assertTrue(result.settingsRestored());
        assertEquals(1, planner().getAllGoals().size());
        assertEquals("Goal A", planner().getAllGoals().get(0).getName());
        assertEquals("Backed Up", new SettingsStore(settings()).load().getDisplayName());
    }

    @Test
    void restoreKeepsACopyOfTheReplacedDatabase() {
        Path zip = makeBackup("Goal A");
        GoalPlanner planner = planner();
        planner.createGoal("Goal B", "", GoalCategory.OTHER, LocalDate.now().plusDays(5));

        BackupService.RestoreResult result = BackupService.restore(zip, db(), settings());

        assertNotNull(result.safetyCopy());
        assertTrue(Files.exists(result.safetyCopy()));
        GoalPlanner before = new GoalPlanner(new SqliteDAL(result.safetyCopy()));
        assertEquals(2, before.getAllGoals().size()); // the state right before the restore
    }

    @Test
    void restoreWorksWhenThereIsNoCurrentData() throws IOException {
        Path zip = makeBackup("Goal A");
        Files.delete(db());
        Files.delete(settings());

        BackupService.RestoreResult result = BackupService.restore(zip, db(), settings());

        assertNull(result.safetyCopy());
        assertEquals(1, planner().getAllGoals().size());
    }

    @Test
    void aBackupWithoutSettingsKeepsTheCurrentSettings() throws IOException {
        planner();
        Path zip = folder.resolve("nosettings.zip");
        BackupService.export(db(), settings(), zip); // no settings file yet
        AppSettings keep = new AppSettings();
        keep.setDisplayName("Keep Me");
        new SettingsStore(settings()).save(keep);

        BackupService.RestoreResult result = BackupService.restore(zip, db(), settings());

        assertFalse(result.settingsRestored());
        assertEquals("Keep Me", new SettingsStore(settings()).load().getDisplayName());
    }

    // ---------------- invalid files change nothing

    private void assertRejectedAndUnchanged(Path bad) {
        GoalPlanner planner = planner();
        planner.createGoal("Current", "", GoalCategory.OTHER, LocalDate.now().plusDays(3));
        assertThrows(ValidationException.class, () -> BackupService.restore(bad, db(), settings()));
        assertEquals("Current", planner().getAllGoals().get(0).getName());
        assertFalse(Files.exists(db().resolveSibling("my-goal-tracker.db.before-restore")));
    }

    @Test
    void aFileThatIsNotAZipIsRejected() throws IOException {
        Path bad = folder.resolve("bad.zip");
        Files.writeString(bad, "this is not a zip file");
        assertRejectedAndUnchanged(bad);
    }

    @Test
    void aZipWithoutTheDatabaseIsRejected() throws IOException {
        Path bad = folder.resolve("nodb.zip");
        try (OutputStream out = Files.newOutputStream(bad); ZipOutputStream zip = new ZipOutputStream(out)) {
            zip.putNextEntry(new ZipEntry("readme.txt"));
            zip.write("hello".getBytes());
            zip.closeEntry();
        }
        assertRejectedAndUnchanged(bad);
    }

    @Test
    void aZipWhoseDatabaseIsGarbageIsRejected() throws IOException {
        Path bad = folder.resolve("garbage.zip");
        try (OutputStream out = Files.newOutputStream(bad); ZipOutputStream zip = new ZipOutputStream(out)) {
            zip.putNextEntry(new ZipEntry(BackupService.DB_ENTRY));
            zip.write("definitely not sqlite".repeat(50).getBytes());
            zip.closeEntry();
        }
        assertRejectedAndUnchanged(bad);
    }

    @Test
    void aSqliteDatabaseWithoutTheAppTablesIsRejected() throws Exception {
        Path other = folder.resolve("other.db");
        try (var c = java.sql.DriverManager.getConnection("jdbc:sqlite:" + other);
             var s = c.createStatement()) {
            s.execute("CREATE TABLE unrelated (id INTEGER)");
        }
        Path bad = folder.resolve("other.zip");
        try (OutputStream out = Files.newOutputStream(bad); ZipOutputStream zip = new ZipOutputStream(out)) {
            zip.putNextEntry(new ZipEntry(BackupService.DB_ENTRY));
            Files.copy(other, zip);
            zip.closeEntry();
        }
        assertRejectedAndUnchanged(bad);
    }

    @Test
    void entryNamesWithPathsAreNeverUsedToWriteFiles() throws IOException {
        Path bad = folder.resolve("evil.zip");
        try (OutputStream out = Files.newOutputStream(bad); ZipOutputStream zip = new ZipOutputStream(out)) {
            zip.putNextEntry(new ZipEntry("../../evil.txt"));
            zip.write("x".getBytes());
            zip.closeEntry();
        }
        assertRejectedAndUnchanged(bad);
        assertFalse(Files.exists(folder.getParent().resolve("evil.txt")));
    }
}

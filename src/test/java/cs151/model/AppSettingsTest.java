package cs151.model;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

/** Tests of the user preferences and of the file they are stored in. */
class AppSettingsTest {

    @TempDir
    Path folder;

    @Test
    void startsWithTheDefaults() {
        AppSettings settings = new AppSettings();
        assertEquals("User", settings.getDisplayName());
        assertEquals("Personal Workspace", settings.getWorkspaceName());
        assertEquals(AppSettings.Accent.INDIGO, settings.getAccent());
        assertEquals(AppSettings.Density.COMFORTABLE, settings.getDensity());
        assertEquals(AppSettings.StartPage.HOME, settings.getStartPage());
        assertEquals(14, settings.getUpcomingDays());
        assertTrue(settings.isShowTodayChip());
        assertTrue(settings.isAnimations());
        assertFalse(settings.isSidebarCollapsed());
    }

    @Test
    void animationsAndTheSidebarStateAreStoredAndCopied() {
        AppSettings settings = new AppSettings();
        settings.setAnimations(false);
        settings.setSidebarCollapsed(true);

        AppSettings copy = settings.copy();
        assertFalse(copy.isAnimations());
        assertTrue(copy.isSidebarCollapsed());

        SettingsStore store = new SettingsStore(folder.resolve("settings.properties"));
        store.save(settings);
        AppSettings loaded = store.load();
        assertFalse(loaded.isAnimations());
        assertTrue(loaded.isSidebarCollapsed());
    }

    @Test
    void collapsingTheSidebarIsNotAnUnsavedChangeButTheAnimationsSettingIs() {
        AppSettings saved = new AppSettings();
        AppSettings draft = saved.copy();
        draft.setSidebarCollapsed(true);
        assertEquals(saved, draft);

        draft.setAnimations(false);
        assertNotEquals(saved, draft);
    }

    @Test
    void anInvalidAnimationsValueKeepsTheDefault() throws IOException {
        Path file = folder.resolve("settings.properties");
        Files.writeString(file, "animations=banana\nsidebarCollapsed=maybe\n");
        AppSettings loaded = new SettingsStore(file).load();
        assertTrue(loaded.isAnimations());       // not "true" or "false": the default stays
        assertFalse(loaded.isSidebarCollapsed());
    }

    @Test
    void namesAreTrimmedAndValidated() {
        AppSettings settings = new AppSettings();
        settings.setDisplayName("  Bhav Judge ");
        assertEquals("Bhav Judge", settings.getDisplayName());

        assertThrows(ValidationException.class, () -> settings.setDisplayName("   "));
        assertThrows(ValidationException.class, () -> settings.setDisplayName(null));
        assertThrows(ValidationException.class, () -> settings.setWorkspaceName(""));
        assertThrows(ValidationException.class, () -> settings.setDisplayName("x".repeat(31)));
        settings.setDisplayName("x".repeat(30)); // exactly the limit is fine
        assertEquals(30, settings.getDisplayName().length());
    }

    @Test
    void aRejectedNameKeepsTheOldOne() {
        AppSettings settings = new AppSettings();
        settings.setDisplayName("Sam");
        assertThrows(ValidationException.class, () -> settings.setDisplayName(""));
        assertEquals("Sam", settings.getDisplayName());
    }

    @Test
    void upcomingWindowMustBeOneOfTheChoices() {
        AppSettings settings = new AppSettings();
        settings.setUpcomingDays(30);
        assertEquals(30, settings.getUpcomingDays());
        assertThrows(ValidationException.class, () -> settings.setUpcomingDays(10));
        assertEquals(30, settings.getUpcomingDays());
    }

    @Test
    void initialsAndFirstName() {
        AppSettings settings = new AppSettings();
        settings.setDisplayName("bhav judge");
        assertEquals("BJ", settings.initials());
        assertEquals("bhav", settings.firstName());

        settings.setDisplayName("Sam");
        assertEquals("S", settings.initials());

        settings.setDisplayName("Ana  Maria  Lopez");
        assertEquals("AL", settings.initials());
    }

    @Test
    void copyIsIndependent() {
        AppSettings original = new AppSettings();
        AppSettings copy = original.copy();
        assertEquals(original, copy);
        copy.setAccent(AppSettings.Accent.ROSE);
        copy.setDisplayName("Other");
        assertEquals(AppSettings.Accent.INDIGO, original.getAccent());
        assertEquals("User", original.getDisplayName());
        assertNotEquals(original, copy);
    }

    @Test
    void accentStyleSetsEveryColourToken() {
        String style = AppSettings.Accent.TEAL.toStyle();
        assertTrue(style.contains("-fx-primary: #0D9488"));
        assertTrue(style.contains("-fx-primary-dark: #0F766E"));
        assertTrue(style.contains("-fx-primary-soft:"));
        assertTrue(style.contains("-fx-primary-mid:"));
        assertTrue(style.contains("-fx-primary-line:"));
    }

    @Test
    void compactRowsAreLowerThanComfortableRows() {
        assertTrue(AppSettings.Density.COMPACT.rowHeight() < AppSettings.Density.COMFORTABLE.rowHeight());
    }

    // ---------------- the file

    @Test
    void missingFileGivesTheDefaults() {
        SettingsStore store = new SettingsStore(folder.resolve("none").resolve("settings.properties"));
        assertEquals(new AppSettings(), store.load());
    }

    @Test
    void saveThenLoadReturnsTheSameSettings() {
        SettingsStore store = new SettingsStore(folder.resolve("data").resolve("settings.properties"));
        AppSettings settings = new AppSettings();
        settings.setDisplayName("Bhav");
        settings.setWorkspaceName("SJSU Workspace");
        settings.setAccent(AppSettings.Accent.AMBER);
        settings.setDensity(AppSettings.Density.COMPACT);
        settings.setStartPage(AppSettings.StartPage.DASHBOARD);
        settings.setUpcomingDays(30);
        settings.setShowTodayChip(false);

        store.save(settings); // also creates the missing folder
        assertEquals(settings, store.load());
    }

    @Test
    void damagedValuesFallBackOneByOne() throws IOException {
        Path file = folder.resolve("settings.properties");
        Files.writeString(file, """
                displayName=
                workspaceName=Lab
                accent=PURPLE
                density=COMPACT
                startPage=NOWHERE
                upcomingDays=banana
                showTodayChip=false
                """);
        AppSettings loaded = new SettingsStore(file).load();
        assertEquals("User", loaded.getDisplayName());           // blank -> default
        assertEquals("Lab", loaded.getWorkspaceName());          // valid -> kept
        assertEquals(AppSettings.Accent.INDIGO, loaded.getAccent());
        assertEquals(AppSettings.Density.COMPACT, loaded.getDensity());
        assertEquals(AppSettings.StartPage.HOME, loaded.getStartPage());
        assertEquals(14, loaded.getUpcomingDays());
        assertFalse(loaded.isShowTodayChip());
    }

    @Test
    void unreadableContentGivesTheDefaults() throws IOException {
        Path file = folder.resolve("settings.properties");
        Files.writeString(file, "\\u00ZZ broken escape");
        assertEquals(new AppSettings(), new SettingsStore(file).load());
    }

    @Test
    void saveToAnImpossibleLocationThrowsPersistenceException() throws IOException {
        Path blocker = folder.resolve("file");
        Files.writeString(blocker, "not a folder");
        SettingsStore store = new SettingsStore(blocker.resolve("settings.properties"));
        assertThrows(PersistenceException.class, () -> store.save(new AppSettings()));
    }
}

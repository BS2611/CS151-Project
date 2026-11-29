package cs151.model;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Properties;

/**
 * Saves the {@link AppSettings} in a small text file ({@code data/settings.properties}) next to the database, so
 * the settings work with every storage strategy. Reading never fails: a missing, unreadable or damaged file, and
 * every single value that is not valid, fall back to the default.
 */
public final class SettingsStore {

    public static final Path DEFAULT_PATH = Paths.get("data", "settings.properties");

    private final Path file;

    public SettingsStore() {
        this(DEFAULT_PATH);
    }

    public SettingsStore(Path file) {
        this.file = file;
    }

    public Path getFile() {
        return file.toAbsolutePath();
    }

    /** Reads the settings; invalid or missing values keep their default. */
    public AppSettings load() {
        AppSettings settings = new AppSettings();
        if (Files.notExists(file)) {
            return settings;
        }
        Properties properties = new Properties();
        try (InputStream in = Files.newInputStream(file)) {
            properties.load(in);
        } catch (IOException | IllegalArgumentException e) {
            return settings;
        }

        try {
            settings.setDisplayName(properties.getProperty("displayName", ""));
        } catch (ValidationException ignored) {
            // keep the default
        }
        try {
            settings.setWorkspaceName(properties.getProperty("workspaceName", ""));
        } catch (ValidationException ignored) {
            // keep the default
        }
        try {
            settings.setAccent(AppSettings.Accent.valueOf(properties.getProperty("accent", "")));
        } catch (IllegalArgumentException ignored) {
            // keep the default
        }
        try {
            settings.setDensity(AppSettings.Density.valueOf(properties.getProperty("density", "")));
        } catch (IllegalArgumentException ignored) {
            // keep the default
        }
        try {
            settings.setStartPage(AppSettings.StartPage.valueOf(properties.getProperty("startPage", "")));
        } catch (IllegalArgumentException ignored) {
            // keep the default
        }
        try {
            settings.setUpcomingDays(Integer.parseInt(properties.getProperty("upcomingDays", "").trim()));
        } catch (NumberFormatException | ValidationException ignored) {
            // keep the default
        }
        settings.setShowTodayChip(flag(properties, "showTodayChip", settings.isShowTodayChip()));
        settings.setAnimations(flag(properties, "animations", settings.isAnimations()));
        settings.setSidebarCollapsed(flag(properties, "sidebarCollapsed", settings.isSidebarCollapsed()));
        return settings;
    }

    /** A yes/no value: only "true" or "false" (any case) count, anything else keeps the fallback. */
    private static boolean flag(Properties properties, String key, boolean fallback) {
        String value = properties.getProperty(key);
        if (value != null) {
            if (value.trim().equalsIgnoreCase("true")) {
                return true;
            }
            if (value.trim().equalsIgnoreCase("false")) {
                return false;
            }
        }
        return fallback;
    }

    /**
     * Writes the settings.
     *
     * @throws PersistenceException if the file cannot be written
     */
    public void save(AppSettings settings) {
        Properties properties = new Properties();
        properties.setProperty("displayName", settings.getDisplayName());
        properties.setProperty("workspaceName", settings.getWorkspaceName());
        properties.setProperty("accent", settings.getAccent().name());
        properties.setProperty("density", settings.getDensity().name());
        properties.setProperty("startPage", settings.getStartPage().name());
        properties.setProperty("upcomingDays", String.valueOf(settings.getUpcomingDays()));
        properties.setProperty("showTodayChip", String.valueOf(settings.isShowTodayChip()));
        properties.setProperty("animations", String.valueOf(settings.isAnimations()));
        properties.setProperty("sidebarCollapsed", String.valueOf(settings.isSidebarCollapsed()));
        try {
            Path parent = file.toAbsolutePath().getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            try (OutputStream out = Files.newOutputStream(file)) {
                properties.store(out, "My Goal Tracker settings");
            }
        } catch (IOException e) {
            throw new PersistenceException("The settings could not be saved.", e);
        }
    }
}

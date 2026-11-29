package cs151.model;

import java.util.Objects;

/**
 * The user's preferences: who they are, how the app looks and what it opens with. It is a plain object that is
 * loaded and saved by {@link SettingsStore}; the pages read it, and the Settings page changes it.
 *
 * <p>Class invariants: the display name and the workspace name are never blank and never longer than
 * {@link #MAX_NAME_LENGTH}; the enum values and {@code upcomingDays} (one of {@link #UPCOMING_CHOICES}) are never
 * null or out of range. {@code sidebarCollapsed} is a window state that is stored with the settings but is not
 * part of {@link #equals}, so collapsing the sidebar never counts as an unsaved change on the Settings page.
 */
public final class AppSettings {

    public static final int MAX_NAME_LENGTH = 30;
    public static final int[] UPCOMING_CHOICES = {7, 14, 30};

    public static final String DEFAULT_NAME = "User";
    public static final String DEFAULT_WORKSPACE = "Personal Workspace";

    /** The accent colour of the app: buttons, highlighted menu item, progress bars and chips. */
    public enum Accent {
        INDIGO("Indigo", "#4F46E5", "#4338CA", "#EEF0FF", "#E0E7FF", "#C7D2FE"),
        TEAL("Teal", "#0D9488", "#0F766E", "#E6F7F5", "#CCEFEA", "#99DDD5"),
        ROSE("Rose", "#E11D48", "#BE123C", "#FFEBF0", "#FFD6E0", "#FDA4B8"),
        AMBER("Amber", "#D97706", "#B45309", "#FEF3E2", "#FDE6C4", "#FBCB8C"),
        SLATE("Slate", "#475569", "#334155", "#EEF1F5", "#E1E6ED", "#C3CCD8");

        private final String label;
        private final String primary;
        private final String dark;
        private final String soft;
        private final String mid;
        private final String line;

        Accent(String label, String primary, String dark, String soft, String mid, String line) {
            this.label = label;
            this.primary = primary;
            this.dark = dark;
            this.soft = soft;
            this.mid = mid;
            this.line = line;
        }

        public String label() {
            return label;
        }

        /** The main colour (buttons, active menu item). */
        public String primary() {
            return primary;
        }

        /** Darker shade for hover and text on light backgrounds. */
        public String dark() {
            return dark;
        }

        /** Very light tint used for chips and highlighted rows. */
        public String soft() {
            return soft;
        }

        /** Light tint used for avatars and "in progress" pills. */
        public String mid() {
            return mid;
        }

        /** Border colour of highlighted cards. */
        public String line() {
            return line;
        }

        /** The inline style that makes a scene use this accent (see {@code Main.applySettings}). */
        public String toStyle() {
            return "-fx-primary: " + primary + "; -fx-primary-dark: " + dark + "; -fx-primary-soft: " + soft
                    + "; -fx-primary-mid: " + mid + "; -fx-primary-line: " + line
                    + "; -ds-indigo: " + primary + "; -ds-indigo-hover: " + dark + "; -ds-indigo-light: " + soft + ";";
        }
    }

    /** How much room tables and cards take. */
    public enum Density {
        COMFORTABLE("Comfortable", 72),
        COMPACT("Compact", 56);

        private final String label;
        private final double rowHeight;

        Density(String label, double rowHeight) {
            this.label = label;
            this.rowHeight = rowHeight;
        }

        public String label() {
            return label;
        }

        /** Height of one row of the Dashboard goal table. */
        public double rowHeight() {
            return rowHeight;
        }
    }

    /** The page the app opens with. */
    public enum StartPage {
        HOME("Home"),
        DASHBOARD("Dashboard"),
        GOALS("Goals");

        private final String label;

        StartPage(String label) {
            this.label = label;
        }

        public String label() {
            return label;
        }

        @Override
        public String toString() {
            return label;
        }
    }

    private String displayName = DEFAULT_NAME;
    private String workspaceName = DEFAULT_WORKSPACE;
    private Accent accent = Accent.INDIGO;
    private Density density = Density.COMFORTABLE;
    private StartPage startPage = StartPage.HOME;
    private int upcomingDays = 14;
    private boolean showTodayChip = true;
    private boolean animations = true;
    private boolean sidebarCollapsed;

    /** Creates the default settings. */
    public AppSettings() {
    }

    /** Returns an independent copy (the Settings page edits a copy and only saves it when the user presses Save). */
    public AppSettings copy() {
        AppSettings copy = new AppSettings();
        copy.displayName = displayName;
        copy.workspaceName = workspaceName;
        copy.accent = accent;
        copy.density = density;
        copy.startPage = startPage;
        copy.upcomingDays = upcomingDays;
        copy.showTodayChip = showTodayChip;
        copy.animations = animations;
        copy.sidebarCollapsed = sidebarCollapsed;
        return copy;
    }

    public String getDisplayName() {
        return displayName;
    }

    /**
     * @throws ValidationException if the name is blank or longer than {@link #MAX_NAME_LENGTH}
     */
    public void setDisplayName(String name) {
        this.displayName = checkName(name, "Display name");
    }

    public String getWorkspaceName() {
        return workspaceName;
    }

    /**
     * @throws ValidationException if the name is blank or longer than {@link #MAX_NAME_LENGTH}
     */
    public void setWorkspaceName(String name) {
        this.workspaceName = checkName(name, "Workspace name");
    }

    private static String checkName(String name, String what) {
        String trimmed = name == null ? "" : name.trim();
        if (trimmed.isEmpty()) {
            throw new ValidationException(what + " cannot be empty.");
        }
        if (trimmed.length() > MAX_NAME_LENGTH) {
            throw new ValidationException(what + " can have at most " + MAX_NAME_LENGTH + " characters.");
        }
        return trimmed;
    }

    public Accent getAccent() {
        return accent;
    }

    public void setAccent(Accent accent) {
        this.accent = Objects.requireNonNull(accent, "accent");
    }

    public Density getDensity() {
        return density;
    }

    public void setDensity(Density density) {
        this.density = Objects.requireNonNull(density, "density");
    }

    public StartPage getStartPage() {
        return startPage;
    }

    public void setStartPage(StartPage startPage) {
        this.startPage = Objects.requireNonNull(startPage, "startPage");
    }

    public int getUpcomingDays() {
        return upcomingDays;
    }

    /**
     * @throws ValidationException if the number of days is not one of {@link #UPCOMING_CHOICES}
     */
    public void setUpcomingDays(int days) {
        for (int choice : UPCOMING_CHOICES) {
            if (choice == days) {
                this.upcomingDays = days;
                return;
            }
        }
        throw new ValidationException("The upcoming window must be 7, 14 or 30 days.");
    }

    public boolean isShowTodayChip() {
        return showTodayChip;
    }

    public void setShowTodayChip(boolean showTodayChip) {
        this.showTodayChip = showTodayChip;
    }

    /** Whether pages fade in, numbers count up and confetti plays (turn off for a calm, instant interface). */
    public boolean isAnimations() {
        return animations;
    }

    public void setAnimations(boolean animations) {
        this.animations = animations;
    }

    /** Whether the sidebar shows only icons. It is changed with the sidebar button, not on the Settings page. */
    public boolean isSidebarCollapsed() {
        return sidebarCollapsed;
    }

    public void setSidebarCollapsed(boolean sidebarCollapsed) {
        this.sidebarCollapsed = sidebarCollapsed;
    }

    /** The first letters of the display name for the avatar, for example "BJ" for "Bhav Judge" (one letter for one word). */
    public String initials() {
        String[] words = displayName.trim().split("\\s+");
        String first = words[0].substring(0, 1);
        String initials = words.length > 1 ? first + words[words.length - 1].substring(0, 1) : first;
        return initials.toUpperCase();
    }

    /** The first word of the display name, used in the greeting. */
    public String firstName() {
        return displayName.trim().split("\\s+")[0];
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof AppSettings that)) {
            return false;
        }
        return upcomingDays == that.upcomingDays && showTodayChip == that.showTodayChip && animations == that.animations
                && displayName.equals(that.displayName) && workspaceName.equals(that.workspaceName)
                && accent == that.accent && density == that.density && startPage == that.startPage;
    }

    @Override
    public int hashCode() {
        return Objects.hash(displayName, workspaceName, accent, density, startPage, upcomingDays, showTodayChip, animations);
    }
}

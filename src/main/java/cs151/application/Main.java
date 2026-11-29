package cs151.application;

import cs151.model.AppSettings;
import cs151.model.BackupService;
import cs151.model.Goal;
import cs151.model.GoalPlanner;
import cs151.model.SettingsStore;
import cs151.model.SeedData;
import cs151.model.SqliteDAL;
import cs151.model.Milestone;
import cs151.model.Task;
import cs151.controller.ProgressController;
import cs151.controller.ProgressListController;
import cs151.controller.MilestoneController;
import cs151.controller.MilestoneListController;
import cs151.controller.TaskController;
import cs151.controller.TaskListController;
import cs151.controller.GoalStatusController;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import cs151.view.BrandLogo;
import cs151.view.GoalDialogs;
import cs151.view.Motion;
import cs151.view.WinFrame;
import cs151.view.WinIcon;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyCodeCombination;
import javafx.scene.input.KeyCombination;
import cs151.view.WindowChrome;
import javafx.scene.Parent;
import javafx.geometry.Pos;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.StageStyle;
import javafx.scene.Scene;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.stage.Stage;

import java.io.IOException;


/**
 * Entry point of the Personal Goal Planner. Opens the window with the Home page and provides the static
 * methods the controllers use to switch between pages.
 */
public class Main extends Application {

    /**
     * The one {@link GoalPlanner} of the application. It is created here (the composition root) with the storage
     * strategy that is used and handed to every controller that needs it (dependency injection).
     */
    private static GoalPlanner goalPlanner;

    private static Scene scene;
    private static Stage stage;
    private static WindowChrome chrome;
    private static StackPane pageHost;
    private static StackPane overlayLayer;

    /** The items of the sidebar that can be highlighted as the current section. */
    public enum NavItem { HOME, DASHBOARD, GOALS, SETTINGS }

    /** The user's preferences (loaded on start, changed on the Settings page). */
    private static final SettingsStore settingsStore = new SettingsStore();
    private static AppSettings settings = new AppSettings();

    /**
     * The section that is showing, so the sidebar highlights the right item.
     */
    private static NavItem activeNav = NavItem.HOME;

    /**
     * Text of the breadcrumb in the top bar, set by every showXxx method.
     */
    private static String breadcrumb = "Home";

    /**
     * Search text typed in the top bar, picked up once by the Goal List page.
     */
    private static String pendingSearch;

    /** Text typed in the top bar, picked up once by the Global Search page. */
    private static String pendingGlobalSearch;

    @Override
    public void start(Stage primaryStage) throws IOException {
        loadFonts();
        WinIcon.setAppId("SJSU.CS151.MyGoalTracker"); // before the window exists, so the task bar uses its icon

        // v0.6: make sure the sample goals and milestones exist on first launch
        goalPlanner = new GoalPlanner(new SqliteDAL());
        SeedData.seedIfEmpty(goalPlanner);
        settings = settingsStore.load();

        stage = primaryStage;
        // Windows/Linux: frameless window with our own buttons. macOS: the normal macOS window frame (UNIFIED:
        // title bar blended with the page), so the real traffic lights, window tiling/snap (hover the green
        // button or drag to an edge), full screen and resizing all work natively.
        stage.initStyle(WindowChrome.isMac() ? StageStyle.UNIFIED : StageStyle.UNDECORATED);

        scene = new Scene(createShell(), 1280, 800);
        scene.getStylesheets().add(
                Main.class.getResource("/cs151/view/css/application.css").toExternalForm()
        );
        applySettings(scene);
        scene.setFill(Color.web("#FFFFFF"));
        Motion.install(scene);

        chrome = new WindowChrome(stage);

        stage.setMinWidth(900);
        stage.setMinHeight(600);
        stage.setTitle("Personal Goal Planner");
        stage.getIcons().setAll(logoIcons());
        stage.setScene(scene);
        installShortcuts(scene);
        stage.show();
        WinIcon.apply(stage); // Windows: sends the logo to the task bar and Alt+Tab (JavaFX does not for this window)

        // Windows: give the frameless window native snap/resize/drag; otherwise move and resize it from Java.
        if (WindowChrome.isMac()) {
            chrome.useNativeFrame();
        } else if (WinFrame.install(stage)) {
            chrome.useNativeFrame();
        } else {
            chrome.installResize(scene);
        }
    }

    /**
     * Builds the root of the window: the current page plus a transparent layer on top of it for toasts.
     * The first page (Home) is put in place here.
     */
    public static Parent createShell() throws IOException {
        pageHost = new StackPane();
        pageHost.getStyleClass().add("window-frame");

        VBox toasts = new VBox(10);
        toasts.setAlignment(Pos.TOP_RIGHT);
        toasts.setPickOnBounds(false);
        toasts.setMouseTransparent(true);
        toasts.setPadding(new javafx.geometry.Insets(70, 24, 0, 24));
        Motion.setToastLayer(toasts);

        // A dimmed layer for pop-up cards (goal details, delete confirmation); a click outside the card closes it.
        overlayLayer = new StackPane();
        overlayLayer.getStyleClass().add("overlay");
        overlayLayer.setVisible(false);
        overlayLayer.setManaged(false);
        overlayLayer.setOnMouseClicked(event -> {
            if (event.getTarget() == overlayLayer) {
                hideOverlay();
            }
        });

        // a transparent layer for the confetti when a goal is completed
        javafx.scene.layout.Pane confetti = new javafx.scene.layout.Pane();
        confetti.setMouseTransparent(true);
        Motion.setConfettiLayer(confetti);

        StackPane shell = new StackPane(pageHost, overlayLayer, confetti, toasts);
        shell.getStyleClass().add("window-shell");
        // the page chosen in Settings (Home by default)
        switch (settings.getStartPage()) {
            case DASHBOARD -> {
                activeNav = NavItem.DASHBOARD;
                breadcrumb = "Workspace  ›  Dashboard";
                pageHost.getChildren().add(loadView("dashboard-view.fxml"));
            }
            case GOALS -> {
                activeNav = NavItem.GOALS;
                breadcrumb = "Goals";
                pageHost.getChildren().add(loadView("goal-list-view.fxml"));
            }
            default -> pageHost.getChildren().add(loadView("home-view.fxml"));
        }
        return shell;
    }

    /** The logo in every size the window icon needs (the task bar and Alt+Tab pick the best fit). */
    private static java.util.List<javafx.scene.image.Image> logoIcons() {
        return BrandLogo.icons();
    }

    /** Keyboard shortcuts of the main window (Ctrl+K for the search box is added by the top bar). */
    private static void installShortcuts(Scene target) {
        shortcut(target, KeyCode.N, () -> showGoalPage());
        shortcut(target, KeyCode.DIGIT1, () -> showHomePage());
        shortcut(target, KeyCode.DIGIT2, () -> showDashboardPage());
        shortcut(target, KeyCode.DIGIT3, () -> showGoalListPage());
        shortcut(target, KeyCode.COMMA, () -> showSettingsPage());
        shortcut(target, KeyCode.SLASH, () -> GoalDialogs.showShortcuts());
    }

    @FunctionalInterface
    private interface Action {
        void run() throws IOException;
    }

    private static void shortcut(Scene target, KeyCode key, Action action) {
        target.getAccelerators().put(new KeyCodeCombination(key, KeyCombination.SHORTCUT_DOWN), () -> {
            try {
                hideOverlay();
                action.run();
            } catch (IOException e) {
                Motion.toast("Could not open the page.", true);
            }
        });
    }

    /** The preferences the pages read (name, accent colour, density, ...). */
    public static AppSettings getSettings() {
        return settings;
    }

    /** Remembers whether the sidebar is collapsed to icons (saved at once; a failure only means it is not kept). */
    public static void setSidebarCollapsed(boolean collapsed) {
        settings.setSidebarCollapsed(collapsed);
        try {
            settingsStore.save(settings);
        } catch (cs151.model.PersistenceException ignored) {
            // the sidebar still changes for this session
        }
    }

    /**
     * Makes the given preferences the current ones: saves them in the settings file and recolours the window.
     *
     * @throws cs151.model.PersistenceException if the file cannot be written (the preferences still apply until the app closes)
     */
    public static void updateSettings(AppSettings newSettings) {
        boolean collapsed = settings.isSidebarCollapsed(); // changed with the sidebar button, not on the Settings page
        settings = newSettings.copy();
        settings.setSidebarCollapsed(collapsed);
        if (scene != null) {
            applySettings(scene);
        }
        settingsStore.save(settings);
    }

    /** Saves a backup ZIP of the goals database and the settings. */
    public static void exportBackup(java.nio.file.Path target) {
        BackupService.export(SqliteDAL.DEFAULT_DB_PATH, settingsStore.getFile(), target);
    }

    /**
     * Replaces the goals database and the settings with the content of a backup ZIP and applies the restored
     * settings (the pages read the data from the database each time, so they show it when they are reopened).
     *
     * @throws cs151.model.ValidationException if the file is not a valid backup (nothing is changed)
     */
    public static BackupService.RestoreResult importBackup(java.nio.file.Path backup) {
        BackupService.RestoreResult result =
                BackupService.restore(backup, SqliteDAL.DEFAULT_DB_PATH, settingsStore.getFile());
        settings = settingsStore.load();
        if (scene != null) {
            applySettings(scene);
        }
        return result;
    }

    /** The location of the settings file (shown on the Settings page). */
    public static java.nio.file.Path getSettingsFile() {
        return settingsStore.getFile();
    }

    /**
     * Puts the accent colour and density of the current preferences on a scene: the colour tokens of the
     * stylesheet are replaced on the root node, and a "compact" style class tightens the spacing.
     */
    public static void applySettings(Scene target) {
        Parent root = target.getRoot();
        Motion.setAnimationsEnabled(settings.isAnimations());
        root.setStyle(settings.getAccent().toStyle());
        root.getStyleClass().remove("compact");
        if (settings.getDensity() == AppSettings.Density.COMPACT) {
            root.getStyleClass().add("compact");
        }
    }

    /** Shows the Settings page. */
    public static void showSettingsPage() throws IOException {
        activeNav = NavItem.SETTINGS;
        breadcrumb = "Workspace  ›  Settings";
        setPage(loadView("settings-view.fxml"));
    }

    /** Deletes all goals (with their milestones, tasks and progress) and stores the sample data again. */
    public static void resetToSampleData() {
        for (Goal goal : goalPlanner.getAllGoals()) {
            goalPlanner.deleteGoal(goal.getId());
        }
        SeedData.seedIfEmpty(goalPlanner);
    }

    /**
     * Puts a freshly loaded page in the window and plays the page transition.
     */
    private static void setPage(Parent page) {
        pageHost.getChildren().setAll(page);
        Motion.pageIn(page);
    }

    /**
     * Shows a pop-up card centred over the page.
     */
    public static void showOverlay(javafx.scene.Node card) {
        overlayLayer.getChildren().setAll(card);
        overlayLayer.setManaged(true);
        overlayLayer.setVisible(true);
        Motion.popIn(overlayLayer, card);
    }

    public static void hideOverlay() {
        overlayLayer.setVisible(false);
        overlayLayer.setManaged(false);
        overlayLayer.getChildren().clear();
    }

    public static Stage getStage() {
        return stage;
    }

    public static WindowChrome getChrome() {
        return chrome;
    }

    /**
     * Loads the bundled Inter font (the typeface used in the Figma design) so it does not need to be installed.
     */
    public static void loadFonts() {
        for (String file : new String[]{"Inter-Regular.ttf", "Inter-Bold.ttf"}) {
            Font.loadFont(Main.class.getResourceAsStream("/cs151/view/fonts/" + file), 12);
        }
    }

    public static NavItem getActiveNav() {
        return activeNav;
    }

    public static String getBreadcrumb() {
        return breadcrumb;
    }

    /**
     * Returns the search text waiting for the Goal List page (and forgets it).
     */
    public static String takePendingSearch() {
        String text = pendingSearch;
        pendingSearch = null;
        return text;
    }

    /** Returns the text waiting for the Global Search page (and forgets it). */
    public static String takePendingGlobalSearch() {
        String text = pendingGlobalSearch;
        pendingGlobalSearch = null;
        return text;
    }

    public static void showHomePage() throws IOException {
        activeNav = NavItem.HOME;
        breadcrumb = "Home";
        setPage(loadView("home-view.fxml"));
    }

    /** Shows the Dashboard page: all goals in a table (soonest target date first) plus the summary panels. */
    public static void showDashboardPage() throws IOException {
        activeNav = NavItem.DASHBOARD;
        breadcrumb = "Workspace  ›  Dashboard";
        setPage(loadView("dashboard-view.fxml"));
    }

    /**
     * Opens the Goal Status page of a goal in its own modal window (the main window cannot be used until it is
     * closed). The window shows the progress of the goal in a pie chart.
     *
     * @param goal     the goal to show
     * @param onClosed run after the window was closed (for example to refresh the page behind it); may be null
     */
    public static void showGoalStatusWindow(Goal goal, Runnable onClosed) throws IOException {
        FXMLLoader loader = createLoader("goal-status-view.fxml");
        Parent root = loader.load();

        Stage dialog = new Stage(StageStyle.TRANSPARENT);
        dialog.initOwner(stage);
        dialog.initModality(Modality.APPLICATION_MODAL);
        dialog.setTitle("Goal Status");
        dialog.getIcons().setAll(logoIcons());

        Scene dialogScene = new Scene(root);
        dialogScene.setFill(Color.TRANSPARENT);
        dialogScene.getStylesheets().add(
                Main.class.getResource("/cs151/view/css/application.css").toExternalForm());
        applySettings(dialogScene);
        dialog.setScene(dialogScene);

        GoalStatusController controller = loader.getController();
        controller.setGoal(goal, dialog);

        // centre the window over the main window once its size is known
        dialog.setOnShown(event -> {
            dialog.setX(stage.getX() + (stage.getWidth() - dialog.getWidth()) / 2);
            dialog.setY(stage.getY() + (stage.getHeight() - dialog.getHeight()) / 2);
        });
        dialog.showAndWait();

        if (controller.isMilestonesRequested()) {
            showMilestoneListPage(goal);
        } else if (onClosed != null) {
            onClosed.run();
        }
    }

    public static void showGoalPage() throws IOException {
        activeNav = NavItem.GOALS;
        breadcrumb = "Goals  \u203A  New Goal";
        setPage(loadView("goal-view.fxml"));
    }

    /**
     * Shows the Goal page in edit mode for an existing goal.
     */
    public static void showEditGoalPage(Goal goal) throws IOException {
        activeNav = NavItem.GOALS;
        breadcrumb = "Goals  \u203A  Edit Goal";
        FXMLLoader loader = createLoader("goal-view.fxml");
        setPage(loader.load());

        cs151.controller.GoalController controller = loader.getController();
        controller.setGoal(goal);
    }

    public static void showGoalListPage() throws IOException {
    showGoalListPage(null);
}

/** Shows the Goal List with the given text pre-filled in its search box (null or blank for none). */
public static void showGoalListPage(String search) throws IOException {
    activeNav = NavItem.GOALS;
    breadcrumb = "Goals";
    pendingSearch = search == null || search.isBlank() ? null : search.trim();
    setPage(loadView("goal-list-view.fxml"));
}

/** Shows the Global Search page. */
public static void showSearchPage() throws IOException {
    showSearchPage(null);
}

/** Shows the Global Search page and runs a search for the given text (null or blank for none). */
public static void showSearchPage(String query) throws IOException {
    pendingGlobalSearch = query == null || query.isBlank() ? null : query.trim();
    activeNav = NavItem.GOALS;
    breadcrumb = "Search";
    setPage(loadView("search-view.fxml"));
}

/** Shows the Milestone page (create form) with the given goal pre-selected. */
public static void showMilestonePage(Goal goal) throws IOException {
    activeNav = NavItem.GOALS;
    breadcrumb = "Goals  ›  New Milestone";
    FXMLLoader loader = createLoader("milestone-view.fxml");
    setPage(loader.load());

    MilestoneController controller = loader.getController();
    controller.setGoal(goal);
}

    /**
     * Shows the Milestone page in edit mode for an existing milestone.
     */
    public static void showMilestoneEditPage(Goal goal, Milestone milestone) throws IOException {
        activeNav = NavItem.GOALS;
        breadcrumb = "Goals  ›  Milestones  ›  Edit Milestone";

        FXMLLoader loader = createLoader("milestone-view.fxml");
        setPage(loader.load());

        MilestoneController controller = loader.getController();
        controller.setGoal(goal);
        controller.setMilestone(milestone);
    }

    /**
     * Shows the Milestone List page with all milestones of the given goal.
     */
    public static void showMilestoneListPage(Goal goal) throws IOException {
        activeNav = NavItem.GOALS;
        breadcrumb = "Goals  \u203A  Milestones";
        FXMLLoader loader = createLoader("milestone-list-view.fxml");
        setPage(loader.load());

        MilestoneListController controller = loader.getController();
        controller.setGoal(goal);
    }

    /**
     * Opens the Task page for the selected milestone.
     */
    public static void showTaskPage(Milestone milestone)
            throws IOException {

        activeNav = NavItem.GOALS;
        breadcrumb = "Goals  ›  Milestones  ›  New Task";

        FXMLLoader loader =
                createLoader("task-view.fxml");

        setPage(loader.load());

        TaskController controller =
                loader.getController();

        controller.setMilestone(milestone);
    }

    /**
     * Opens the Task List page for the selected milestone.
     */
    public static void showTaskListPage(Milestone milestone)
            throws IOException {

        activeNav = NavItem.GOALS;
        breadcrumb = "Goals  ›  Milestones  ›  Tasks";

        FXMLLoader loader =
                createLoader("task-list-view.fxml");

        setPage(loader.load());

        TaskListController controller =
                loader.getController();

        controller.setMilestone(milestone);
    }

    /**
     * Shows the Progress page (add a progress note) for the given task.
     */
    public static void showProgressPage(Task task)
            throws IOException {

        activeNav = NavItem.GOALS;
        breadcrumb = "Goals  ›  Milestones  ›  Tasks  ›  New Progress";

        FXMLLoader loader =
                createLoader("progress-view.fxml");

        setPage(loader.load());

        ProgressController controller =
                loader.getController();

        controller.setTask(task);
    }

    /**
     * Shows all stored progress entries for the selected task.
     */
    public static void showProgressListPage(Task task)
            throws IOException {

        activeNav = NavItem.GOALS;
        breadcrumb =
                "Goals  ›  Milestones  ›  Tasks  ›  Progress History";

        FXMLLoader loader =
                createLoader("progress-list-view.fxml");

        setPage(loader.load());

        ProgressListController controller =
                loader.getController();

        controller.setTask(task);
    }

    private static FXMLLoader createLoader(String fileName) {
        FXMLLoader loader = new FXMLLoader(
                Main.class.getResource("/cs151/view/" + fileName)
        );
        loader.setControllerFactory(Main::createController);
        return loader;
    }

    /**
     * Creates a controller for the FXML loader. A controller that has a constructor taking a {@link GoalPlanner}
     * receives the shared one; the others (for example the sidebar) are created with their default constructor.
     */
    private static Object createController(Class<?> type) {
        try {
            try {
                return type.getConstructor(GoalPlanner.class).newInstance(goalPlanner);
            } catch (NoSuchMethodException noModelNeeded) {
                return type.getDeclaredConstructor().newInstance();
            }
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Cannot create controller " + type.getName(), e);
        }
    }

    private static Parent loadView(String fileName) throws IOException {
        return createLoader(fileName).load();
    }

    public static void main(String[] args) {
        launch();
    }
}

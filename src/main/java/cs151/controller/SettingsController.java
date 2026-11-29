package cs151.controller;

import cs151.application.Main;
import cs151.model.AppSettings;
import cs151.model.AppSettings.Accent;
import cs151.model.AppSettings.Density;
import cs151.model.AppSettings.StartPage;
import cs151.model.Goal;
import cs151.model.GoalPlanner;
import cs151.model.PersistenceException;
import cs151.model.SqliteDAL;
import cs151.model.ValidationException;
import cs151.view.GoalDialogs;
import cs151.view.Motion;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.HBox;
import javafx.scene.shape.Circle;
import javafx.stage.FileChooser;
import org.kordamp.ikonli.javafx.FontIcon;

import java.io.File;
import java.io.IOException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * Controller of the Settings page (settings-view.fxml). The page edits a <em>draft</em> copy of the
 * {@link AppSettings}: the controls change the draft, the Save button makes it the real settings (and stores it in
 * the settings file), and leaving the page without saving drops it. The accent colour and density are previewed
 * on this page while editing.
 */
public class SettingsController {

    private final GoalPlanner goalPlanner;

    /** The copy of the settings that the controls edit. */
    private AppSettings draft = Main.getSettings().copy();

    /** Selects the control that shows the current value of the draft again (used by "Restore defaults"). */
    private final List<Runnable> syncers = new ArrayList<>();

    private boolean hasNameError;

    @FXML private HBox pageRoot;
    @FXML private Label avatarPreview;
    @FXML private TextField nameField;
    @FXML private TextField workspaceField;
    @FXML private Label nameError;
    @FXML private HBox accentBox;
    @FXML private HBox densityBox;
    @FXML private HBox startBox;
    @FXML private HBox todayBox;
    @FXML private HBox animationsBox;
    @FXML private javafx.scene.layout.StackPane aboutLogo;
    @FXML private HBox upcomingBox;
    @FXML private Label databasePath;
    @FXML private Label settingsPath;
    @FXML private Label storedCounts;
    @FXML private Label dirtyChip;
    @FXML private Button saveButton;

    /** Receives the one shared GoalPlanner (dependency injection, see Main); it is used for the stored-data counts. */
    public SettingsController(GoalPlanner goalPlanner) {
        this.goalPlanner = goalPlanner;
    }

    @FXML
    private void initialize() {
        nameField.setText(draft.getDisplayName());
        workspaceField.setText(draft.getWorkspaceName());
        nameField.textProperty().addListener((observable, old, text) -> readNames());
        workspaceField.textProperty().addListener((observable, old, text) -> readNames());

        buildAccentChoice();
        densityBox.getChildren().add(segmented(List.of(Density.values()), Density::label,
                draft::getDensity, value -> {
                    draft.setDensity(value);
                    previewAppearance();
                }));
        startBox.getChildren().add(segmented(List.of(StartPage.values()), StartPage::label,
                draft::getStartPage, draft::setStartPage));
        upcomingBox.getChildren().add(segmented(List.of(7, 14, 30), days -> days + " days",
                draft::getUpcomingDays, draft::setUpcomingDays));
        buildSwitch(todayBox, draft::isShowTodayChip, draft::setShowTodayChip);
        buildSwitch(animationsBox, draft::isAnimations, draft::setAnimations);
        aboutLogo.getChildren().add(cs151.view.BrandLogo.node(30));

        databasePath.setText(SqliteDAL.DEFAULT_DB_PATH.toAbsolutePath().toString());
        settingsPath.setText(Main.getSettingsFile().toString());
        databasePath.setTooltip(new Tooltip(databasePath.getText()));
        settingsPath.setTooltip(new Tooltip(settingsPath.getText()));
        showCounts();

        previewAppearance();
        refresh();
    }

    // ------------------------------------------------------------------ building the controls

    /** A row of round colour buttons; the selected one has a ring. */
    private void buildAccentChoice() {
        ToggleGroup group = new ToggleGroup();
        List<ToggleButton> swatches = new ArrayList<>();
        for (Accent accent : Accent.values()) {
            ToggleButton swatch = new ToggleButton();
            swatch.setToggleGroup(group);
            swatch.setUserData(accent);
            swatch.getStyleClass().add("swatch");
            swatch.setStyle("-fx-background-color: " + accent.primary() + ";");
            swatch.setGraphic(new FontIcon("fas-check"));
            swatch.setTooltip(new Tooltip(accent.label()));
            swatch.setFocusTraversable(true);
            swatches.add(swatch);
        }
        accentBox.getChildren().setAll(swatches);
        keepOneSelected(group);
        group.selectedToggleProperty().addListener((observable, old, selected) -> {
            if (selected != null) {
                draft.setAccent((Accent) selected.getUserData());
                previewAppearance();
                refresh();
            }
        });
        Runnable sync = () -> swatches.stream()
                .filter(swatch -> swatch.getUserData() == draft.getAccent())
                .findFirst().ifPresent(swatch -> group.selectToggle(swatch));
        syncers.add(sync);
        sync.run();
    }

    /**
     * A segmented control (a row of buttons of which exactly one is selected).
     *
     * @param values  the choices, in order
     * @param label   the text of a choice
     * @param current reads the current value from the draft
     * @param setter  writes the chosen value into the draft
     */
    private <T> HBox segmented(List<T> values, Function<T, String> label, Supplier<T> current, Consumer<T> setter) {
        ToggleGroup group = new ToggleGroup();
        HBox box = new HBox();
        box.getStyleClass().add("seg-group");
        List<ToggleButton> buttons = new ArrayList<>();
        for (int i = 0; i < values.size(); i++) {
            ToggleButton button = new ToggleButton(label.apply(values.get(i)));
            button.setToggleGroup(group);
            button.setUserData(values.get(i));
            button.getStyleClass().add("seg-button");
            if (i == 0) {
                button.getStyleClass().add("seg-first");
            }
            if (i == values.size() - 1) {
                button.getStyleClass().add("seg-last");
            }
            buttons.add(button);
        }
        box.getChildren().setAll(buttons);
        keepOneSelected(group);
        group.selectedToggleProperty().addListener((observable, old, selected) -> {
            if (selected != null) {
                @SuppressWarnings("unchecked")
                T value = (T) selected.getUserData();
                setter.accept(value);
                refresh();
            }
        });
        Runnable sync = () -> buttons.stream()
                .filter(button -> button.getUserData().equals(current.get()))
                .findFirst().ifPresent(button -> group.selectToggle(button));
        syncers.add(sync);
        sync.run();
        return box;
    }

    /** Clicking the selected button of a group would deselect it; this puts the selection back. */
    private static void keepOneSelected(ToggleGroup group) {
        group.selectedToggleProperty().addListener((observable, old, selected) -> {
            if (selected == null && old != null) {
                group.selectToggle(old);
            }
        });
    }

    /** An on/off switch that edits one yes/no value of the draft. */
    private void buildSwitch(HBox holder, Supplier<Boolean> current, Consumer<Boolean> setter) {
        ToggleButton toggle = new ToggleButton();
        toggle.getStyleClass().add("switch");
        Circle thumb = new Circle(8);
        thumb.getStyleClass().add("switch-thumb");
        toggle.setGraphic(thumb);
        toggle.setFocusTraversable(true);
        Runnable look = () -> {
            toggle.setAlignment(toggle.isSelected() ? Pos.CENTER_RIGHT : Pos.CENTER_LEFT);
            toggle.setTooltip(new Tooltip(toggle.isSelected() ? "On" : "Off"));
        };
        toggle.selectedProperty().addListener((observable, old, on) -> {
            setter.accept(on);
            look.run();
            refresh();
        });
        syncers.add(() -> toggle.setSelected(current.get()));
        toggle.setSelected(current.get());
        look.run();
        holder.getChildren().setAll(toggle);
    }

    // ------------------------------------------------------------------ reacting to changes

    /** Reads the two name fields into the draft; a rejected name shows the message and blocks saving. */
    private void readNames() {
        String error = null;
        try {
            draft.setDisplayName(nameField.getText());
        } catch (ValidationException e) {
            error = e.getMessage();
        }
        try {
            draft.setWorkspaceName(workspaceField.getText());
        } catch (ValidationException e) {
            if (error == null) {
                error = e.getMessage();
            }
        }
        hasNameError = error != null;
        nameError.setText(error == null ? "" : error);
        nameError.setVisible(hasNameError);
        nameError.setManaged(hasNameError);
        refresh();
    }

    /** Shows the draft's accent colour and density on this page only (other pages keep the saved ones). */
    private void previewAppearance() {
        pageRoot.setStyle(draft.getAccent().toStyle());
        pageRoot.getStyleClass().remove("compact");
        if (draft.getDensity() == Density.COMPACT) {
            pageRoot.getStyleClass().add("compact");
        }
    }

    /** Updates the avatar preview and the Save button (enabled only for a valid, changed draft). */
    private void refresh() {
        avatarPreview.setText(draft.initials());
        boolean changed = !draft.equals(Main.getSettings());
        saveButton.setDisable(!changed || hasNameError);
        dirtyChip.setVisible(changed);
        dirtyChip.setManaged(changed);
    }

    private void showCounts() {
        List<Goal> goals = goalPlanner.getAllGoals();
        int milestones = goals.stream().mapToInt(goal -> goalPlanner.getMilestonesForGoal(goal.getId()).size()).sum();
        int tasks = goalPlanner.getOverallSummary().totalTasks();
        storedCounts.setText(goals.size() + (goals.size() == 1 ? " goal" : " goals") + "  ·  "
                + milestones + (milestones == 1 ? " milestone" : " milestones") + "  ·  "
                + tasks + (tasks == 1 ? " task" : " tasks"));
    }

    // ------------------------------------------------------------------ buttons

    @FXML
    private void save() throws IOException {
        try {
            Main.updateSettings(draft);
        } catch (PersistenceException e) {
            Motion.toast("The settings apply now but could not be saved to the file.", true);
        }
        Main.showSettingsPage(); // reload, so the sidebar and the top bar show the new name
        Motion.toast("Settings saved.", false);
    }

    @FXML
    private void restoreDefaults() {
        // the controls are bound to this very draft object, so its values are replaced instead of the object
        AppSettings defaults = new AppSettings();
        draft.setDisplayName(defaults.getDisplayName());
        draft.setWorkspaceName(defaults.getWorkspaceName());
        draft.setAccent(defaults.getAccent());
        draft.setDensity(defaults.getDensity());
        draft.setStartPage(defaults.getStartPage());
        draft.setUpcomingDays(defaults.getUpcomingDays());
        draft.setShowTodayChip(defaults.isShowTodayChip());
        draft.setAnimations(defaults.isAnimations());
        nameField.setText(draft.getDisplayName());
        workspaceField.setText(draft.getWorkspaceName());
        syncers.forEach(Runnable::run);
        previewAppearance();
        readNames();
    }

    @FXML
    private void resetData() {
        GoalDialogs.confirmDanger("Reset to sample data?",
                "All of your goals, milestones, tasks and progress entries will be permanently deleted and the sample "
                        + "goals will be stored again. This cannot be undone.",
                "Reset data", () -> {
                    try {
                        Main.resetToSampleData();
                        Main.showSettingsPage();
                        Motion.toast("Sample data restored.", false);
                    } catch (RuntimeException | IOException e) {
                        Motion.toast("The data could not be reset.", true);
                    }
                });
    }

    /** Asks for a file name and saves a backup ZIP there. */
    @FXML
    private void exportBackup() {
        FileChooser chooser = zipChooser("Export a backup");
        chooser.setInitialFileName("my-goal-tracker-backup-" + LocalDate.now() + ".zip");
        File target = chooser.showSaveDialog(Main.getStage());
        if (target == null) {
            return; // cancelled
        }
        try {
            Main.exportBackup(target.toPath());
            Motion.toast("Backup saved: " + target.getName(), false);
        } catch (PersistenceException e) {
            Motion.toast("The backup could not be saved.", true);
        }
    }

    /** Asks for a backup ZIP, confirms, and then replaces the current data with it. */
    @FXML
    private void importBackup() {
        File file = zipChooser("Choose a backup to restore").showOpenDialog(Main.getStage());
        if (file == null) {
            return; // cancelled
        }
        GoalDialogs.confirmDanger("Restore this backup?",
                "Your current goals, milestones, tasks and settings will be replaced with the content of \""
                        + file.getName() + "\". A copy of the current database is kept next to it "
                        + "(my-goal-tracker.db.before-restore).",
                "Restore backup", () -> {
                    try {
                        Main.importBackup(file.toPath());
                        Main.showSettingsPage();
                        Motion.toast("Backup restored.", false);
                    } catch (ValidationException e) {
                        Motion.toast(e.getMessage(), true);
                    } catch (PersistenceException | IOException e) {
                        Motion.toast("The backup could not be restored.", true);
                    }
                });
    }

    private static FileChooser zipChooser(String title) {
        FileChooser chooser = new FileChooser();
        chooser.setTitle(title);
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("Backup files (*.zip)", "*.zip"));
        File home = new File(System.getProperty("user.home", "."));
        if (home.isDirectory()) {
            chooser.setInitialDirectory(home);
        }
        return chooser;
    }

    @FXML
    private void goBack() throws IOException {
        Main.showHomePage();
    }
}

package cs151.controller;

import cs151.application.Main;
import cs151.view.BrandLogo;
import cs151.view.GoalDialogs;
import cs151.view.WindowChrome;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.ContentDisplay;
import javafx.scene.control.Label;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.control.Button;
import org.kordamp.ikonli.javafx.FontIcon;

import java.io.IOException;

/** Controller of the shared sidebar (sidebar-view.fxml): navigates to Home, the Dashboard or the Goal List and marks the active item. */
public class SidebarController {

    @FXML
    private Button homeNav;

    @FXML
    private Button dashboardNav;

    @FXML
    private Button goalsNav;

    @FXML
    private Button settingsNav;

    @FXML
    private javafx.scene.control.Label goalsBadge;

    @FXML
    private VBox sidebar;

    @FXML
    private StackPane brandLogo;

    @FXML
    private VBox brandText;

    @FXML
    private Button collapseButton;

    @FXML
    private FontIcon collapseIcon;

    @FXML
    private Label navSection;

    @FXML
    private Button helpNav;

    @FXML
    private Label helpHint;

    @FXML
    private HBox dbChip;

    @FXML
    private Label dbText;

    @FXML
    private FontIcon dbCloud;

    private static final double EXPANDED_WIDTH = 234;
    private static final double COLLAPSED_WIDTH = 72;
    /** Below this window width the sidebar shows only icons, whatever the saved choice is. */
    private static final double NARROW_WINDOW = 1000;

    private boolean collapsed;
    private final Tooltip expandTip = new Tooltip("Expand the sidebar");
    private final Tooltip dbTip = new Tooltip("Local database · Saved");
    /** Kept in a field because the scene only holds it weakly (a page is rebuilt on every navigation). */
    private final javafx.beans.value.ChangeListener<Number> widthListener = (observable, old, width) -> applyCollapsed();

    private final cs151.model.GoalPlanner goalPlanner;

    /** Receives the one shared GoalPlanner (dependency injection, see Main); it is only used for the goal count. */
    public SidebarController(cs151.model.GoalPlanner goalPlanner) {
        this.goalPlanner = goalPlanner;
    }

    @FXML
    private HBox trafficLights;

    @FXML
    private HBox brandRow;

    @FXML
    private void initialize() {
        Button active = switch (Main.getActiveNav()) {
            case HOME -> homeNav;
            case DASHBOARD -> dashboardNav;
            case GOALS -> goalsNav;
            case SETTINGS -> settingsNav;
        };
        active.getStyleClass().add("nav-item-active");

        // number of goals next to "Goals" (light on the highlighted item)
        goalsBadge.setText(String.valueOf(goalPlanner.getAllGoals().size()));
        if (active == goalsNav) {
            goalsBadge.getStyleClass().add("nav-badge-active");
        }

        // the logo of the Figma design (drawn with shapes, see BrandLogo)
        brandLogo.getChildren().add(BrandLogo.node(34));
        brandLogo.setOnMouseClicked(event -> {
            if (collapsed) {
                toggleCollapsed();
            }
        });

        // collapsed (icons only): the saved choice, or automatically when the window is narrow
        collapsed = Main.getSettings().isSidebarCollapsed();
        applyCollapsed();
        sidebar.sceneProperty().addListener((observable, old, scene) -> {
            if (scene != null) {
                scene.widthProperty().addListener(new javafx.beans.value.WeakChangeListener<>(widthListener));
                applyCollapsed();
            }
        });

        // macOS uses the real system title bar with its own traffic lights, so nothing is drawn here for it.
        // (The custom traffic lights are kept hidden; they only exist for a frameless window.)
        if (Main.getChrome() != null && !WindowChrome.isMac()) {
            Main.getChrome().makeDraggable(brandRow);
        }
    }

    @FXML
    private void openHome() throws IOException {
        Main.showHomePage();
    }

    @FXML
    private void openDashboard() throws IOException {
        Main.showDashboardPage();
    }

    @FXML
    private void openGoals() throws IOException {
        Main.showGoalListPage();
    }

    @FXML
    private void openSettings() throws IOException {
        Main.showSettingsPage();
    }

    @FXML
    private void openHelp() {
        GoalDialogs.showShortcuts();
    }

    /** The chevron button of the sidebar (and a click on the logo while it is collapsed). */
    @FXML
    private void toggleCollapsed() {
        collapsed = !collapsed;
        Main.setSidebarCollapsed(collapsed);
        applyCollapsed();
    }

    /** Shows the sidebar with labels or as a narrow icon strip with tooltips. */
    private void applyCollapsed() {
        boolean narrowWindow = sidebar.getScene() != null && sidebar.getScene().getWidth() > 0
                && sidebar.getScene().getWidth() < NARROW_WINDOW;
        boolean icons = collapsed || narrowWindow;

        double width = icons ? COLLAPSED_WIDTH : EXPANDED_WIDTH;
        sidebar.setMinWidth(width);
        sidebar.setPrefWidth(width);
        sidebar.setMaxWidth(width);
        sidebar.getStyleClass().remove("sidebar-collapsed");
        if (icons) {
            sidebar.getStyleClass().add("sidebar-collapsed");
        }

        brandRow.setAlignment(icons ? javafx.geometry.Pos.CENTER : javafx.geometry.Pos.CENTER_LEFT);
        brandRow.setPadding(new javafx.geometry.Insets(0, 0, 18, icons ? 0 : 6));
        for (Node hidden : new Node[]{brandText, navSection, goalsBadge, helpHint, dbText, dbCloud}) {
            hidden.setVisible(!icons);
            hidden.setManaged(!icons);
        }
        // with icons only, the logo is the way back; with labels the chevron is
        collapseButton.setVisible(!icons);
        collapseButton.setManaged(!icons);
        collapseIcon.setIconLiteral("fas-angle-double-left");
        brandLogo.setCursor(icons ? javafx.scene.Cursor.HAND : javafx.scene.Cursor.DEFAULT);
        if (icons) {
            Tooltip.install(brandLogo, expandTip);
        } else {
            Tooltip.uninstall(brandLogo, expandTip);
        }

        for (Button item : new Button[]{homeNav, dashboardNav, goalsNav, settingsNav, helpNav}) {
            item.setContentDisplay(icons ? ContentDisplay.GRAPHIC_ONLY : ContentDisplay.LEFT);
            item.setTooltip(icons ? new Tooltip(item.getText()) : null);
        }
        if (icons) {
            Tooltip.install(dbChip, dbTip);
        } else {
            Tooltip.uninstall(dbChip, dbTip);
        }
    }

    @FXML
    private void closeWindow() {
        Platform.exit();
    }

    @FXML
    private void minimizeWindow() {
        if (Main.getChrome() != null) {
            Main.getChrome().minimize();
        }
    }

    @FXML
    private void toggleMaximize() {
        if (Main.getChrome() != null) {
            Main.getChrome().toggleMaximize();
        }
    }
}

package cs151.controller;

import cs151.application.Main;
import cs151.view.WindowChrome;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.layout.HBox;
import javafx.scene.control.Button;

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

package cs151.controller;

import cs151.application.Main;
import cs151.model.GoalPlanner;
import cs151.view.Pills;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;

import java.io.IOException;
import java.util.Map;

/**
 * Controller of the Home page: the number of goals per status, and buttons that open the Dashboard,
 * Goal, Goal List and Search pages.
 */
public class HomeController {

    @FXML
    private FlowPane glanceFlow;

    @FXML
    private FlowPane cardFlow;

    private final GoalPlanner goalPlanner;

    /** Receives the one shared {@link GoalPlanner} (dependency injection, see Main). */
    public HomeController(GoalPlanner goalPlanner) {
        this.goalPlanner = goalPlanner;
    }

    @FXML
    private void initialize() {
        showGoalsAtAGlance();

        // four action cards in a row, or two by two when the window is narrow
        cardFlow.widthProperty().addListener((observable, old, width) -> layoutCards(width.doubleValue()));
    }

    /** Dashboard button: opens the Dashboard page. */
    @FXML
    private void openDashboardPage() throws IOException {
        Main.showDashboardPage();
    }

    /** Create Goal button: opens the Goal page. */
    @FXML
    private void openGoalPage() throws IOException {
        Main.showGoalPage();
    }

    /** List Goals button: opens the Goal List page. */
    @FXML
    private void openGoalListPage() throws IOException {
        Main.showGoalListPage();
    }

    /** Search button: opens the Global Search page. */
    @FXML
    private void openSearchPage() throws IOException {
        Main.showSearchPage();
    }

    /** The total number of goals and one small entry (coloured dot, number, name) for every status. */
    private void showGoalsAtAGlance() {
        Map<String, Integer> perStatus = goalPlanner.getStatusSummary();
        int total = perStatus.values().stream().mapToInt(Integer::intValue).sum();

        Label totalLabel = new Label(total + (total == 1 ? " goal" : " goals"));
        totalLabel.getStyleClass().add("footer-strong");
        glanceFlow.getChildren().add(totalLabel);

        for (Map.Entry<String, Integer> entry : perStatus.entrySet()) {
            Label dot = new Label();
            // "pill-ok" -> "dot-ok", so the dot has the colour of the status pill
            dot.getStyleClass().addAll("dot", "dot-" + Pills.statusStyle(entry.getKey()).substring(5));
            Label number = new Label(String.valueOf(entry.getValue()));
            number.getStyleClass().add("stat-number");
            Label name = new Label(entry.getKey());
            name.getStyleClass().add("stat-name");
            HBox stat = new HBox(8, dot, number, name);
            stat.setAlignment(Pos.CENTER_LEFT);
            stat.getStyleClass().add("glance-stat");
            glanceFlow.getChildren().add(stat);
        }
    }

    private void layoutCards(double width) {
        if (width <= 0) {
            return;
        }
        int columns = width >= 860 ? 4 : 2;
        // one pixel less than the exact share, so rounding can never push the last card into a new row
        double each = Math.floor((width - cardFlow.getHgap() * (columns - 1) - 1) / columns);
        for (Node card : cardFlow.getChildren()) {
            ((Region) card).setPrefWidth(each);
        }
    }
}

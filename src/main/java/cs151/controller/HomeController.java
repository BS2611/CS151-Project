package cs151.controller;

import cs151.application.Main;
import cs151.model.Goal;
import cs151.model.GoalPlanner;
import cs151.model.UpcomingMilestone;
import cs151.view.Formats;
import cs151.view.Motion;
import cs151.view.Pills;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.shape.Arc;
import javafx.scene.shape.ArcType;
import javafx.scene.shape.Circle;
import javafx.scene.shape.StrokeLineCap;

import java.io.IOException;
import java.util.List;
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

    @FXML
    private Label greetingLabel;

    @FXML
    private StackPane ringHolder;

    @FXML
    private Label ringCaption;

    @FXML
    private Label nextDue;

    @FXML
    private Label nextTitle;

    @FXML
    private Label nextDetail;

    @FXML
    private Button nextOpen;

    @FXML
    private Label cadenceTitle;

    @FXML
    private Label cadenceDetail;

    /** The goal of the milestone in the "Next up" card (null when nothing is coming up). */
    private Goal nextGoal;

    private final GoalPlanner goalPlanner;

    /** Receives the one shared {@link GoalPlanner} (dependency injection, see Main). */
    public HomeController(GoalPlanner goalPlanner) {
        this.goalPlanner = goalPlanner;
    }

    @FXML
    private void initialize() {
        showGoalsAtAGlance();
        showOverview();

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

    /** The greeting, the progress ring, the "Next up" card and the weekly cadence banner. */
    private void showOverview() {
        List<Goal> goals = goalPlanner.getAllGoals();
        int active = goalPlanner.getOverallSummary().activeGoals();
        List<UpcomingMilestone> thisWeek = goalPlanner.getUpcomingMilestones(7);
        greetingLabel.setText(Formats.greeting(Main.getSettings().firstName()) + ". "
                + Formats.plural(active, "active goal") + ", " + Formats.plural(thisWeek.size(), "milestone")
                + " due this week.");

        // overall progress: the average of the values the Goal Status chart shows (same as the Dashboard)
        int average = (int) Math.round(goals.stream()
                .mapToInt(g -> g.getStatus().chartProgress(g.getProgress())).average().orElse(0));
        ringHolder.getChildren().setAll(progressRing(average));
        ringCaption.setText("Average over " + Formats.plural(goals.size(), "goal"));

        // the nearest open milestone
        List<UpcomingMilestone> upcoming = goalPlanner.getUpcomingMilestones(365);
        if (upcoming.isEmpty()) {
            nextDue.setVisible(false);
            nextDue.setManaged(false);
            nextTitle.setText("Nothing coming up");
            nextDetail.setText("No open milestone has a target date ahead. Create a goal and add milestones to plan your next steps.");
            nextOpen.setVisible(false);
            nextOpen.setManaged(false);
        } else {
            UpcomingMilestone next = upcoming.get(0);
            nextGoal = goalPlanner.getGoal(next.milestone().getGoalId());
            nextDue.setText(Formats.dueText(next.milestone().getTargetDate()));
            nextTitle.setText(next.milestone().getMilestoneName());
            nextDetail.setText(next.goalName() + "  \u00B7  " + Formats.date(next.milestone().getTargetDate()));
        }

        int finished = goalPlanner.getTasksCompletedSince(java.time.LocalDate.now().minusDays(7));
        cadenceTitle.setText(Formats.plural(finished, "task") + " completed this week");
        cadenceDetail.setText(Formats.cadenceDetail(thisWeek.isEmpty() ? null : thisWeek.get(0)));
    }

    /** A ring that fills clockwise from the top, with the percentage in the middle. */
    private static Node progressRing(int percent) {
        double radius = 48;
        double size = radius * 2 + 14;
        double centre = size / 2;
        Circle track = new Circle(centre, centre, radius);
        track.getStyleClass().add("ring-track");
        Arc arc = new Arc(centre, centre, radius, radius, 90, 0);
        arc.setType(ArcType.OPEN);
        arc.setStrokeLineCap(StrokeLineCap.ROUND);
        arc.getStyleClass().add("ring-arc");
        // a Pane of fixed size keeps the ring in place while the arc grows (a partly drawn arc has smaller bounds)
        javafx.scene.layout.Pane canvas = new javafx.scene.layout.Pane(track, arc);
        canvas.setMinSize(size, size);
        canvas.setPrefSize(size, size);
        canvas.setMaxSize(size, size);

        Label value = new Label();
        value.getStyleClass().add("ring-value");
        Motion.countUp(value, percent, "%");
        Motion.animate(750, fraction -> arc.setLength(-360.0 * percent / 100.0 * fraction));
        StackPane ring = new StackPane(canvas, value);
        ring.setMaxSize(size, size);
        return ring;
    }

    /** "Open milestones" of the Next up card. */
    @FXML
    private void openNext() throws IOException {
        if (nextGoal != null) {
            Main.showMilestoneListPage(nextGoal);
        }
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

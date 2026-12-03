package cs151.controller;

import cs151.model.Goal;
import cs151.model.GoalPlanner;
import cs151.model.GoalStatus;
import cs151.model.Milestone;
import cs151.model.MilestoneStatus;
import cs151.view.Formats;
import cs151.view.Motion;
import cs151.view.Pills;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.chart.PieChart;
import javafx.scene.control.Label;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import javafx.stage.WindowEvent;
import org.kordamp.ikonli.javafx.FontIcon;

import java.util.List;

/**
 * Controller of the Goal Status window (goal-status-view.fxml). It is shown by Main.showGoalStatusWindow as a
 * modal window and draws the progress of one goal in a PieChart with exactly two labelled slices,
 * "Completed" and "Remaining". How much is "Completed" depends on the goal's status, see
 * {@link GoalStatus#chartProgress(int)}.
 */
public class GoalStatusController {

    @FXML
    private StackPane root;

    @FXML
    private VBox card;

    @FXML
    private HBox headerRow;

    @FXML
    private HBox pillBox;

    @FXML
    private Label nameLabel;

    @FXML
    private Label descriptionLabel;

    @FXML
    private PieChart goalPie;

    @FXML
    private Label donutValue;

    @FXML
    private HBox legendBox;

    @FXML
    private Label captionLabel;

    @FXML
    private HBox factsBox;

    private final GoalPlanner goalPlanner;
    private Stage window;
    private boolean milestonesRequested;
    private double dragOffsetX;
    private double dragOffsetY;

    /** Receives the one shared {@link GoalPlanner} (dependency injection, see Main). */
    public GoalStatusController(GoalPlanner goalPlanner) {
        this.goalPlanner = goalPlanner;
    }

    @FXML
    private void initialize() {
        // The header is the handle for moving the (frameless) window.
        headerRow.setOnMousePressed(event -> {
            if (window != null) {
                dragOffsetX = event.getScreenX() - window.getX();
                dragOffsetY = event.getScreenY() - window.getY();
            }
        });
        headerRow.setOnMouseDragged(event -> {
            if (window != null) {
                window.setX(event.getScreenX() - dragOffsetX);
                window.setY(event.getScreenY() - dragOffsetY);
            }
        });
    }

    /**
     * Fills the window with the goal and connects it to its stage.
     *
     * @precondition goal is not null and window already has its scene
     * @postcondition the pie chart has two slices, Completed and Remaining, that add up to 100
     */
    public void setGoal(Goal goal, Stage window) {
        this.window = window;
        GoalStatus status = goal.getStatus();

        // header: category, status and target date
        pillBox.getChildren().setAll(
                Pills.pill(goal.getCategory().label(), Pills.categoryStyle(goal.getCategory().label())),
                Pills.statusPill(status.label()),
                dateChip(goal));

        nameLabel.setText(goal.getName());
        String description = goal.getDescription() == null ? "" : goal.getDescription().trim();
        descriptionLabel.setText(description);
        descriptionLabel.setVisible(!description.isEmpty());
        descriptionLabel.setManaged(!description.isEmpty());

        // the chart: always exactly two slices
        int completed = status.chartProgress(goal.getProgress());
        int remaining = 100 - completed;
        boolean finished = status == GoalStatus.COMPLETED;
        goalPie.getStyleClass().add(finished ? "pie-ok" : "pie-main");
        goalPie.setData(FXCollections.observableArrayList(
                new PieChart.Data("Completed " + completed + "%", completed),
                new PieChart.Data("Remaining " + remaining + "%", remaining)));

        if (completed == 0 || completed == 100) {
            goalPie.getData().forEach(GoalStatusController::removeOutline);
        }

        donutValue.setText(completed + "%");
        legendBox.getChildren().setAll(
                legendItem("Completed", completed, finished ? "legend-dot-ok" : "legend-dot-main"),
                legendItem("Remaining", remaining, "legend-dot-rest"));
        captionLabel.setText(status.chartCaption());

        buildFacts(goal);

        // Esc closes the window; the card grows in when the window appears.
        window.getScene().addEventFilter(KeyEvent.KEY_PRESSED, event -> {
            if (event.getCode() == KeyCode.ESCAPE) {
                close();
            }
        });
        window.addEventHandler(WindowEvent.WINDOW_SHOWN, event -> Motion.popIn(root, card));
    }

    /** True if the user left the window with the "View milestones" button (so the caller opens that page). */
    public boolean isMilestonesRequested() {
        return milestonesRequested;
    }

    /** Back / close button: closes the window. */
    @FXML
    private void close() {
        window.close();
    }

    /** View milestones button: closes the window and asks the caller to open the milestones of this goal. */
    @FXML
    private void viewMilestones() {
        milestonesRequested = true;
        window.close();
    }

    /**
     * Removes the white outline of a slice. When one slice is empty (0%) or the other one is the whole circle
     * (100%), the outline of the full slice would otherwise be drawn as a thin line at the top of the ring.
     * Both slices (and their labels) stay in the chart.
     */
    private static void removeOutline(PieChart.Data data) {
        Runnable apply = () -> {
            if (data.getNode() != null) {
                data.getNode().setStyle("-fx-border-color: transparent;");
            }
        };
        apply.run();
        data.nodeProperty().addListener((observable, old, node) -> apply.run());
    }

    private Label dateChip(Goal goal) {
        Label chip = new Label("Target: " + Formats.date(goal.getTargetDate()));
        chip.setGraphic(new FontIcon("far-calendar-alt"));
        chip.setGraphicTextGap(6);
        chip.getStyleClass().add("date-chip");
        return chip;
    }

    private HBox legendItem(String name, int value, String dotStyle) {
        Region dot = new Region();
        dot.getStyleClass().addAll("legend-dot", dotStyle);
        Label label = new Label(name + "  " + value + "%");
        label.getStyleClass().add("cell-title");
        HBox item = new HBox(8, dot, label);
        item.setAlignment(Pos.CENTER_LEFT);
        return item;
    }

    /** The four small facts under the chart: milestones, tasks, creation date and time left. */
    private void buildFacts(Goal goal) {
        List<Milestone> milestones = goalPlanner.getMilestonesForGoal(goal.getId());
        long milestonesDone = milestones.stream().filter(m -> m.getStatus() == MilestoneStatus.COMPLETED).count();
        int tasks = 0;
        for (Milestone milestone : milestones) {
            tasks += goalPlanner.getTasksForMilestone(milestone.getId()).size();
        }
        boolean closed = goal.getStatus() == GoalStatus.COMPLETED || goal.getStatus() == GoalStatus.ABANDONED;
        String timeLeft = closed ? Formats.date(goal.getTargetDate()) : Formats.dueText(goal.getTargetDate());

        factsBox.getChildren().setAll(
                fact("MILESTONES", milestonesDone + " of " + milestones.size() + " done"),
                fact("TASKS", tasks + (tasks == 1 ? " task" : " tasks")),
                fact("CREATED", Formats.shortDate(goal.getCreationDate())),
                fact("TARGET", timeLeft));
    }

    private VBox fact(String name, String value) {
        Label title = new Label(name);
        title.getStyleClass().add("kpi-label");
        Label text = new Label(value);
        text.getStyleClass().add("cell-title");
        VBox box = new VBox(4, title, text);
        box.getStyleClass().add("dialog-row");
        HBox.setHgrow(box, Priority.ALWAYS);
        box.setMaxWidth(Double.MAX_VALUE);
        return box;
    }
}

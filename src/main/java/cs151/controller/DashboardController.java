package cs151.controller;

import cs151.application.Main;
import cs151.model.Goal;
import cs151.model.GoalCategory;
import cs151.model.GoalPlanner;
import cs151.model.GoalStatus;
import cs151.model.Milestone;
import cs151.model.MilestoneStatus;
import cs151.model.OverallSummary;
import cs151.model.OverdueItems;
import cs151.model.Task;
import cs151.model.TaskStatus;
import cs151.model.UpcomingMilestone;
import cs151.view.Formats;
import cs151.view.Motion;
import cs151.view.Pills;
import javafx.beans.binding.Bindings;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.DateCell;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.input.KeyCode;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import org.kordamp.ikonli.javafx.FontIcon;

import java.io.IOException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * Controller of the Dashboard page (dashboard-view.fxml). It shows four summary cards, all goals in a
 * {@link TableView} sorted by target date (soonest first) and three side panels (overdue items, upcoming
 * milestones and the weekly cadence). Clicking a goal opens its Goal Status window (a modal window with a pie chart).
 * Overdue items can be marked as done or moved to a new date straight from the panel.
 *
 * <p>The numbers come from {@link GoalPlanner}; this class only decides how they are drawn.
 */
public class DashboardController {

    /** Height of a table row: 72 (comfortable) or 56 (compact), chosen in Settings. */
    private final double rowHeight = Main.getSettings().getDensity().rowHeight();
    private static final double HEADER_HEIGHT = 52;
    /** How many days ahead the "Upcoming milestones" panel looks (7, 14 or 30, chosen in Settings). */
    private final int upcomingDays = Main.getSettings().getUpcomingDays();
    private static final int MAX_SIDE_ITEMS = 4;
    private static final String ALL = "All";

    /** The order of the table: target date ascending, then name (so goals with the same date have a fixed order). */
    private static final Comparator<Goal> BY_TARGET_DATE =
            Comparator.comparing(Goal::getTargetDate).thenComparing(Goal::getName, String.CASE_INSENSITIVE_ORDER);

    /** Something a click in a side panel can do; it may fail while loading a page. */
    @FunctionalInterface
    private interface Navigation {
        void go() throws IOException;
    }

    /**
     * One entry of a side panel: kind tag, title, second line, its date and what a click does. Overdue entries also
     * know how to mark themselves as done and how to move to a new date (both null for the upcoming entries).
     */
    private record SideItem(String kind, String title, String detail, LocalDate date, Navigation open,
                            Runnable markDone, Consumer<LocalDate> reschedule) {
    }

    /** What the table shows below a goal's name: finished and total milestones and the next open one. */
    private record GoalInfo(int done, int total, String next) {
    }

    @FXML
    private Label greetingLabel;

    @FXML
    private FlowPane kpiFlow;
    @FXML
    private Label activeBadge;
    @FXML
    private Label activeValue;
    @FXML
    private Label activeSub;
    @FXML
    private Label completedBadge;
    @FXML
    private Label completedValue;
    @FXML
    private Label completedSub;
    @FXML
    private Label dueBadge;
    @FXML
    private Label dueValue;
    @FXML
    private Label dueSub;
    @FXML
    private Label progressBadge;
    @FXML
    private Label progressValue;
    @FXML
    private Label progressSub;
    @FXML
    private ProgressBar overallBar;

    @FXML
    private GridPane mainGrid;
    @FXML
    private ColumnConstraints sideColumn;
    @FXML
    private VBox sidePane;

    @FXML
    private FlowPane categoryChips;
    @FXML
    private Label countChip;
    @FXML
    private TableView<Goal> goalsTable;
    @FXML
    private TableColumn<Goal, Goal> goalColumn;
    @FXML
    private TableColumn<Goal, Goal> dateColumn;
    @FXML
    private TableColumn<Goal, Goal> statusColumn;
    @FXML
    private TableColumn<Goal, Goal> progressColumn;
    @FXML
    private Label countLabel;

    @FXML
    private VBox overduePanel;
    @FXML
    private FontIcon overdueIcon;
    @FXML
    private Label overdueTitle;
    @FXML
    private Label overdueTag;
    @FXML
    private VBox overdueList;
    @FXML
    private VBox upcomingList;
    @FXML
    private Label upcomingSubtitle;
    @FXML
    private Label cadenceTitle;
    @FXML
    private Label cadenceDetail;

    private final GoalPlanner goalPlanner;

    private final ObservableList<Goal> rows = FXCollections.observableArrayList();
    private List<Goal> allGoals = List.of();
    private final Map<Long, Goal> goalsById = new HashMap<>();
    private final Map<Long, GoalInfo> goalInfo = new HashMap<>();
    private String selectedCategory = ALL;

    /** Receives the one shared {@link GoalPlanner} (dependency injection, see Main). */
    public DashboardController(GoalPlanner goalPlanner) {
        this.goalPlanner = goalPlanner;
    }

    @FXML
    private void initialize() {
        greetingLabel.setText(Formats.greeting(Main.getSettings().firstName()));
        upcomingSubtitle.setText("Scheduled for the next " + upcomingDays + " days");
        goalsTable.setFixedCellSize(rowHeight);
        setUpTable();

        // Responsive: four cards in a row (two by two when narrow); side panels move below the table when narrow.
        kpiFlow.widthProperty().addListener((observable, old, width) -> layoutCards(width.doubleValue()));
        mainGrid.widthProperty().addListener((observable, old, width) -> layoutMain(width.doubleValue()));

        refresh();
    }

    // ------------------------------------------------------------------ buttons

    /** Back button: returns to the Home page. */
    @FXML
    private void goBack() throws IOException {
        Main.showHomePage();
    }

    @FXML
    private void viewAllGoals() throws IOException {
        Main.showGoalListPage();
    }

    @FXML
    private void createGoal() throws IOException {
        Main.showGoalPage();
    }

    // ------------------------------------------------------------------ loading

    /** Reads everything again from the model and redraws the whole page. */
    private void refresh() {
        allGoals = goalPlanner.getAllGoals();
        goalsById.clear();
        goalInfo.clear();
        for (Goal goal : allGoals) {
            goalsById.put(goal.getId(), goal);
            List<Milestone> milestones = goalPlanner.getMilestonesForGoal(goal.getId());
            int done = (int) milestones.stream().filter(m -> m.getStatus() == MilestoneStatus.COMPLETED).count();
            String next = milestones.stream().filter(m -> isOpen(m))
                    .map(Milestone::getMilestoneName).findFirst().orElse("");
            goalInfo.put(goal.getId(), new GoalInfo(done, milestones.size(), next));
        }

        showSummaryCards();
        buildChips();
        applyFilter();
        buildOverduePanel();
        buildUpcomingPanel();
    }

    private static boolean isOpen(Milestone milestone) {
        return milestone.getStatus() != MilestoneStatus.COMPLETED && milestone.getStatus() != MilestoneStatus.SKIPPED;
    }

    private static boolean isActive(Goal goal) {
        return goal.getStatus() != GoalStatus.COMPLETED && goal.getStatus() != GoalStatus.ABANDONED;
    }

    private void showSummaryCards() {
        OverallSummary summary = goalPlanner.getOverallSummary();
        LocalDate today = LocalDate.now();

        // active goals
        Set<GoalCategory> activeCategories = new LinkedHashSet<>();
        for (Goal goal : allGoals) {
            if (isActive(goal)) {
                activeCategories.add(goal.getCategory());
            }
        }
        long createdThisMonth = allGoals.stream()
                .filter(g -> g.getCreationDate().getYear() == today.getYear()
                        && g.getCreationDate().getMonth() == today.getMonth())
                .count();
        activeValue.setText(String.valueOf(summary.activeGoals()));
        activeBadge.setText("+" + createdThisMonth + " this month");
        activeSub.setText("Across " + activeCategories.size()
                + (activeCategories.size() == 1 ? " active category" : " active categories"));

        // completed goals
        completedValue.setText(String.valueOf(summary.completedGoals()));
        completedBadge.setText(Math.round(summary.completionRate()) + "% success rate");
        completedSub.setText(summary.completedGoals() + " of " + summary.totalGoals() + " goals completed");

        // due this week: open milestones and active goals whose date is within the next 7 days
        int milestonesDue = goalPlanner.getUpcomingMilestones(7).size();
        int goalsDue = (int) allGoals.stream()
                .filter(g -> isActive(g) && !g.getTargetDate().isBefore(today)
                        && !g.getTargetDate().isAfter(today.plusDays(7)))
                .count();
        int due = milestonesDue + goalsDue;
        dueValue.setText(String.valueOf(due));
        dueBadge.setText(due > 0 ? "Needs attention" : "All clear");
        dueBadge.getStyleClass().removeAll("kpi-badge-amber", "kpi-badge-green");
        dueBadge.getStyleClass().add(due > 0 ? "kpi-badge-amber" : "kpi-badge-green");
        dueSub.setText(plural(milestonesDue, "milestone") + ", " + plural(goalsDue, "goal"));

        // overall progress: the average of the values the Goal Status chart shows
        int average = (int) Math.round(allGoals.stream()
                .mapToInt(g -> g.getStatus().chartProgress(g.getProgress())).average().orElse(0));
        long inProgress = allGoals.stream().filter(g -> g.getStatus() == GoalStatus.IN_PROGRESS).count();
        progressValue.setText(average + "%");
        progressBadge.setText(inProgress + " in progress");
        overallBar.setProgress(average / 100.0);
        progressSub.setText("Average over " + plural(allGoals.size(), "goal"));
    }

    private static String plural(long count, String noun) {
        return count + " " + noun + (count == 1 ? "" : "s");
    }

    // ------------------------------------------------------------------ goals table

    private void setUpTable() {
        goalsTable.setItems(rows);
        goalsTable.setPlaceholder(new Label("No goals yet. Create your first goal to see it here."));

        // The table is as tall as its rows, so the page (not the table) scrolls.
        goalsTable.prefHeightProperty().bind(Bindings.createDoubleBinding(
                () -> Math.max(3, rows.size()) * rowHeight + HEADER_HEIGHT + 2, rows));
        goalsTable.minHeightProperty().bind(goalsTable.prefHeightProperty());
        goalsTable.maxHeightProperty().bind(goalsTable.prefHeightProperty());

        // Every column shows the whole Goal and draws it in its own way.
        for (TableColumn<Goal, Goal> column : List.of(goalColumn, dateColumn, statusColumn, progressColumn)) {
            column.setCellValueFactory(cell -> new ReadOnlyObjectWrapper<>(cell.getValue()));
            column.setSortable(false);
        }
        goalColumn.setCellFactory(column -> cellOf(this::goalCell));
        dateColumn.setCellFactory(column -> cellOf(this::dateCell));
        statusColumn.setCellFactory(column -> cellOf(goal -> Pills.statusPill(goal.getStatus().label())));
        progressColumn.setCellFactory(column -> cellOf(this::progressCell));

        // The required order: Target Date ascending (the header shows the arrow).
        dateColumn.setComparator(BY_TARGET_DATE);
        dateColumn.setSortType(TableColumn.SortType.ASCENDING);
        dateColumn.setSortable(true);
        goalsTable.getSortOrder().setAll(dateColumn);

        // A click on a goal (or Enter on the selected one) opens its Goal Status window.
        goalsTable.setRowFactory(table -> {
            TableRow<Goal> row = new TableRow<>();
            row.setOnMouseClicked(event -> {
                if (event.getButton() == MouseButton.PRIMARY && !row.isEmpty()) {
                    openStatus(row.getItem());
                }
            });
            return row;
        });
        goalsTable.setOnKeyPressed(event -> {
            Goal selected = goalsTable.getSelectionModel().getSelectedItem();
            if (event.getCode() == KeyCode.ENTER && selected != null) {
                openStatus(selected);
            }
        });
    }

    private TableCell<Goal, Goal> cellOf(Function<Goal, Node> content) {
        return new TableCell<>() {
            @Override
            protected void updateItem(Goal goal, boolean empty) {
                super.updateItem(goal, empty);
                setText(null);
                setGraphic(empty || goal == null ? null : content.apply(goal));
            }
        };
    }

    /** Round avatar in the colour of the category, the goal's name and a line with its milestones. */
    private Node goalCell(Goal goal) {
        FontIcon icon = new FontIcon(categoryIcon(goal.getCategory()));
        StackPane avatar = new StackPane(icon);
        avatar.getStyleClass().addAll("avatar-chip", "avatar-" + goal.getCategory().name().toLowerCase());

        Label title = label(goal.getName(), "cell-title");
        GoalInfo info = goalInfo.getOrDefault(goal.getId(), new GoalInfo(0, 0, ""));
        String text;
        if (info.total() == 0) {
            text = "No milestones yet";
        } else if (info.done() == info.total()) {
            text = "All " + info.total() + " milestones completed";
        } else {
            text = info.done() + "/" + info.total() + "  ·  Next: " + info.next();
        }
        VBox texts = new VBox(3, title, label(text, "cell-sub"));
        texts.setAlignment(Pos.CENTER_LEFT);
        texts.setMinWidth(0);

        HBox box = new HBox(10, avatar, texts);
        box.setAlignment(Pos.CENTER_LEFT);
        // a long name is cut with "...", so the whole text is available when the mouse rests on it
        javafx.scene.control.Tooltip.install(box, new javafx.scene.control.Tooltip(
                goal.getName() + "\n" + (info.total() == 0 ? "No milestones yet"
                        : info.done() + " of " + info.total() + " milestones completed"
                        + (info.next().isEmpty() ? "" : "\nNext: " + info.next()))));
        return box;
    }

    private static String categoryIcon(GoalCategory category) {
        return switch (category) {
            case ACADEMIC -> "fas-graduation-cap";
            case CAREER -> "fas-briefcase";
            case HEALTH -> "fas-heartbeat";
            case FINANCIAL -> "fas-piggy-bank";
            case PERSONAL -> "fas-user";
            case OTHER -> "fas-star";
        };
    }

    /** Target date with a calendar icon and how far away (or overdue) it is. */
    private Node dateCell(Goal goal) {
        LocalDate target = goal.getTargetDate();
        long days = Formats.daysFromToday(target);
        boolean finished = !isActive(goal);
        boolean late = !finished && days < 0;
        boolean soon = !finished && days >= 0 && days <= 14;

        FontIcon icon = new FontIcon(late ? "fas-exclamation-circle" : soon ? "far-clock" : "far-calendar-alt");
        icon.getStyleClass().add(late ? "date-icon-late" : soon ? "date-icon-warn" : "date-icon");
        HBox top = new HBox(8, icon,
                label(Formats.date(target), late ? "cell-title-late" : soon ? "cell-title-warn" : "cell-title"));
        top.setAlignment(Pos.CENTER_LEFT);

        String text;
        if (finished) {
            text = goal.getStatus().label();
        } else if (days < 0) {
            text = Formats.overdueText(target);
        } else if (days == 0) {
            text = "Due today";
        } else {
            text = days + (days == 1 ? " day left" : " days left");
        }
        VBox box = new VBox(3, top, label(text, late ? "cell-sub-late" : soon ? "cell-sub-warn" : "cell-sub"));
        box.setAlignment(Pos.CENTER_LEFT);
        return box;
    }

    /** Progress bar and percentage (the same value the Goal Status chart shows). */
    private Node progressCell(Goal goal) {
        int percent = goal.getStatus().chartProgress(goal.getProgress());
        boolean done = goal.getStatus() == GoalStatus.COMPLETED;
        ProgressBar bar = new ProgressBar(percent / 100.0);
        bar.setMaxWidth(Double.MAX_VALUE);
        bar.setPrefWidth(90);
        if (done) {
            bar.getStyleClass().add("bar-ok");
        }
        Label text = label(percent + "%", "progress-percent", done ? "progress-percent-ok" : "progress-percent-main");
        text.setMinWidth(Label.USE_PREF_SIZE);
        HBox box = new HBox(10, bar, text);
        HBox.setHgrow(bar, Priority.ALWAYS);
        box.setAlignment(Pos.CENTER_LEFT);
        return box;
    }

    /** Category chips: "All" plus every category that has goals. They only filter; the order never changes. */
    private void buildChips() {
        categoryChips.getChildren().clear();
        ToggleGroup group = new ToggleGroup();

        List<ToggleButton> chips = new ArrayList<>();
        chips.add(chip(ALL + " (" + allGoals.size() + ")", ALL, group));
        for (GoalCategory category : GoalCategory.values()) {
            long count = allGoals.stream().filter(g -> g.getCategory() == category).count();
            if (count > 0) {
                chips.add(chip(category.label() + " (" + count + ")", category.label(), group));
            }
        }
        if (chips.stream().noneMatch(c -> c.getUserData().equals(selectedCategory))) {
            selectedCategory = ALL;
        }
        for (ToggleButton chip : chips) {
            chip.setSelected(chip.getUserData().equals(selectedCategory));
        }
        categoryChips.getChildren().addAll(chips);

        group.selectedToggleProperty().addListener((observable, old, now) -> {
            if (now == null) {
                old.setSelected(true); // one chip always stays selected
            } else {
                selectedCategory = (String) now.getUserData();
                applyFilter();
            }
        });
    }

    private ToggleButton chip(String text, String key, ToggleGroup group) {
        ToggleButton chip = new ToggleButton(text);
        chip.getStyleClass().addAll("chip", "chip-indigo");
        chip.setUserData(key);
        chip.setToggleGroup(group);
        chip.setFocusTraversable(false);
        return chip;
    }

    /** Puts the goals of the selected category in the table, sorted by target date ascending. */
    private void applyFilter() {
        List<Goal> shown = allGoals.stream()
                .filter(g -> ALL.equals(selectedCategory) || g.getCategory().label().equals(selectedCategory))
                .sorted(BY_TARGET_DATE)
                .toList();
        rows.setAll(shown);
        goalsTable.getSortOrder().setAll(dateColumn);
        goalsTable.sort();
        countChip.setText(plural(shown.size(), "goal"));
        countLabel.setText(shown.isEmpty() ? "No goals" : "Sorted by target date  ·  1–" + shown.size()
                + " of " + shown.size());
    }

    // ------------------------------------------------------------------ side panels

    private void buildOverduePanel() {
        OverdueItems overdue = goalPlanner.getOverdueItems();
        List<SideItem> items = new ArrayList<>();
        for (Goal goal : overdue.goals()) {
            items.add(new SideItem("GOAL", goal.getName(), goal.getCategory().label(), goal.getTargetDate(),
                    () -> Main.showGoalStatusWindow(goal, this::refresh),
                    () -> goalPlanner.markGoalCompleted(goal.getId()),
                    date -> goalPlanner.updateGoal(goal.getId(), goal.getName(), goal.getDescription(),
                            goal.getCategory(), date, goal.getStatus(), goal.getProgress())));
        }
        for (Milestone milestone : overdue.milestones()) {
            Goal goal = goalsById.get(milestone.getGoalId());
            items.add(new SideItem("MILESTONE", milestone.getMilestoneName(), goal == null ? "" : goal.getName(),
                    milestone.getTargetDate(), () -> openMilestones(goal),
                    () -> goalPlanner.markMilestoneCompleted(milestone.getId()),
                    date -> goalPlanner.updateMilestone(milestone.getId(), milestone.getMilestoneName(), date,
                            milestone.getStatus())));
        }
        for (Task task : overdue.tasks()) {
            Milestone milestone = goalPlanner.getMilestone(task.getMilestoneId());
            Goal goal = goalsById.get(milestone.getGoalId());
            String where = (goal == null ? "" : goal.getName() + "  ›  ") + milestone.getMilestoneName();
            items.add(new SideItem("TASK", task.getDescription(), where, task.getDueDate(),
                    () -> Main.showTaskListPage(milestone),
                    () -> goalPlanner.markTaskCompleted(task.getId()),
                    date -> goalPlanner.updateTask(task.getId(), task.getDescription(), date, task.getPriority(),
                            task.getStatus())));
        }
        items.sort(Comparator.comparing(SideItem::date));

        overdueList.getChildren().clear();
        overduePanel.getStyleClass().remove("panel-danger");
        overdueTitle.getStyleClass().remove("panel-title-danger");
        overdueIcon.getStyleClass().removeAll("alert-icon-ok");
        if (items.isEmpty()) {
            overdueTitle.setText("Overdue items");
            overdueIcon.setIconLiteral("fas-check-circle");
            overdueIcon.getStyleClass().add("alert-icon-ok");
            overdueTag.setVisible(false);
            overdueTag.setManaged(false);
            overdueList.getChildren().add(emptyState("Nothing is overdue. Nice work."));
            return;
        }
        overduePanel.getStyleClass().add("panel-danger");
        overdueTitle.getStyleClass().add("panel-title-danger");
        overdueIcon.setIconLiteral("fas-exclamation-triangle");
        overdueTitle.setText("Overdue items (" + items.size() + ")");
        overdueTag.setVisible(true);
        overdueTag.setManaged(true);
        for (SideItem item : items.subList(0, Math.min(MAX_SIDE_ITEMS, items.size()))) {
            overdueList.getChildren().add(overdueItem(item));
        }
        if (items.size() > MAX_SIDE_ITEMS) {
            overdueList.getChildren().add(label("+ " + (items.size() - MAX_SIDE_ITEMS) + " more", "helper-text"));
        }
    }

    /** A boxed kind tag with the overdue text, the title, the second line and the two action buttons. */
    private Node overdueItem(SideItem item) {
        Label kind = label(item.kind(), "kind-tag");
        kind.setMinWidth(Region.USE_PREF_SIZE); // the tag always shows its whole word
        HBox top = new HBox(8, kind,
                label("Overdue by " + overdueDays(item.date()) + " (" + Formats.shortDate(item.date()) + ")",
                        "overdue-text"));
        top.setAlignment(Pos.CENTER_LEFT);

        Button done = miniButton("Mark Done", "fas-check", "mini-done");
        done.setOnAction(event -> act(item.markDone(), capitalize(item.kind()) + " marked as completed."));
        Button later = miniButton("Reschedule", "far-calendar-alt", "mini-plain");
        later.setOnAction(event -> showReschedule(item));
        HBox actions = new HBox(8, done, later);
        actions.setAlignment(Pos.CENTER_LEFT);

        return listItem(item, top, label(item.title(), "cell-title"), label(item.detail(), "cell-sub"), actions);
    }

    private static String overdueDays(LocalDate date) {
        long days = Math.abs(Formats.daysFromToday(date));
        return days + (days == 1 ? " day" : " days");
    }

    private static String capitalize(String kind) {
        return kind.charAt(0) + kind.substring(1).toLowerCase();
    }

    private Button miniButton(String text, String icon, String styleClass) {
        Button button = new Button(text, new FontIcon(icon));
        button.setGraphicTextGap(6);
        button.getStyleClass().addAll("mini-button", styleClass);
        button.setFocusTraversable(false);
        button.setMinWidth(Region.USE_PREF_SIZE);
        // the card behind the button opens a page when it is clicked; the button must not do that as well
        button.addEventHandler(MouseEvent.MOUSE_CLICKED, MouseEvent::consume);
        return button;
    }

    /**
     * Runs a change of the data. A rule of the model (for example "cannot exceed the goal's target date") is shown
     * to the user as an error message; on success the page shows the new situation.
     */
    private void act(Runnable action, String successMessage) {
        try {
            action.run();
        } catch (RuntimeException e) {
            Motion.toast(e.getMessage() == null ? "That did not work." : e.getMessage(), true);
            return;
        }
        Motion.toast(successMessage, false);
        refresh();
    }

    /** A small pop-up card with a date picker (no day before today) to move an overdue item to a new date. */
    private void showReschedule(SideItem item) {
        LocalDate today = LocalDate.now();

        Label title = label("Reschedule " + item.kind().toLowerCase(), "dialog-title");
        Label what = label(item.title(), "page-subtitle");
        what.setWrapText(true);

        DatePicker picker = new DatePicker(today.isAfter(item.date()) ? today : item.date());
        picker.setEditable(false);
        picker.setMaxWidth(Double.MAX_VALUE);
        picker.setDayCellFactory(p -> new DateCell() {
            @Override
            public void updateItem(LocalDate date, boolean empty) {
                super.updateItem(date, empty);
                setDisable(empty || date.isBefore(today));
            }
        });
        VBox field = new VBox(6, label("New date", "field-label"), picker);

        Button cancel = new Button("Cancel");
        cancel.getStyleClass().add("secondary-button");
        cancel.setOnAction(event -> Main.hideOverlay());
        Button save = new Button("Save new date");
        save.getStyleClass().add("primary-button");
        save.setOnAction(event -> {
            LocalDate chosen = picker.getValue();
            if (chosen == null) {
                Motion.toast("Please choose a date.", true);
                return;
            }
            Main.hideOverlay();
            act(() -> item.reschedule().accept(chosen), "Moved to " + Formats.date(chosen) + ".");
        });
        HBox buttons = new HBox(10, cancel, save);
        buttons.setAlignment(Pos.CENTER_RIGHT);

        VBox card = new VBox(14, title, what, field, buttons);
        card.getStyleClass().add("dialog-card");
        card.setMaxWidth(420);
        card.setMaxHeight(Region.USE_PREF_SIZE);
        Main.showOverlay(card);
    }

    private void buildUpcomingPanel() {
        List<UpcomingMilestone> upcoming = goalPlanner.getUpcomingMilestones(upcomingDays);
        upcomingList.getChildren().clear();
        if (upcoming.isEmpty()) {
            upcomingList.getChildren().add(emptyState("No milestones are due in the next " + upcomingDays + " days."));
        }
        List<UpcomingMilestone> shown = upcoming.subList(0, Math.min(MAX_SIDE_ITEMS, upcoming.size()));
        for (int i = 0; i < shown.size(); i++) {
            upcomingList.getChildren().add(upcomingItem(shown.get(i), i == 0));
        }
        if (upcoming.size() > MAX_SIDE_ITEMS) {
            upcomingList.getChildren().add(label("+ " + (upcoming.size() - MAX_SIDE_ITEMS) + " more", "helper-text"));
        }

        // The banner under the panels: tasks finished in the last 7 days and the next milestone.
        int finished = goalPlanner.getTasksCompletedSince(LocalDate.now().minusDays(7));
        List<UpcomingMilestone> thisWeek = goalPlanner.getUpcomingMilestones(7);
        cadenceTitle.setText(plural(finished, "task") + " completed this week");
        if (thisWeek.isEmpty()) {
            cadenceDetail.setText("No open milestone is due in the next 7 days.");
        } else {
            UpcomingMilestone next = thisWeek.get(0);
            cadenceDetail.setText("Next: " + next.milestone().getMilestoneName() + " (" + next.goalName() + "), "
                    + Formats.shortDate(next.milestone().getTargetDate()) + ".");
        }
    }

    /**
     * One upcoming milestone. The first one is highlighted and shows how many of its tasks are done; the others show
     * their due date.
     */
    private Node upcomingItem(UpcomingMilestone entry, boolean first) {
        Milestone milestone = entry.milestone();
        Goal goal = goalsById.get(milestone.getGoalId());
        SideItem item = new SideItem("MILESTONE", milestone.getMilestoneName(), entry.goalName(),
                milestone.getTargetDate(), () -> openMilestones(goal), null, null);

        HBox top;
        if (first) {
            boolean soon = Formats.daysFromToday(milestone.getTargetDate()) <= 2;
            top = new HBox(8,
                    label(Formats.dueText(milestone.getTargetDate()), "due-chip", soon ? "due-chip-soon" : "due-chip-later"),
                    Pills.statusPill(milestone.getStatus().label()));
        } else {
            FontIcon calendar = new FontIcon("far-calendar-alt");
            calendar.getStyleClass().add("date-icon");
            top = new HBox(8, calendar,
                    label("Due " + Formats.date(milestone.getTargetDate()), "due-text"),
                    Pills.statusPill(milestone.getStatus().label()));
        }
        top.setAlignment(Pos.CENTER_LEFT);

        VBox card = listItem(item, top, label(item.title(), "cell-title"), label(item.detail(), "cell-sub"));
        if (first) {
            card.getStyleClass().add("list-item-highlight");
            List<Task> tasks = goalPlanner.getTasksForMilestone(milestone.getId());
            long done = tasks.stream().filter(t -> t.getStatus() == TaskStatus.COMPLETED).count();
            int percent = tasks.isEmpty() ? 0 : (int) Math.round(100.0 * done / tasks.size());
            HBox caption = new HBox(label("Progress", "cell-sub"), growingSpacer(),
                    label(percent + "%", "progress-percent", "progress-percent-main"));
            caption.setAlignment(Pos.CENTER_LEFT);
            ProgressBar bar = new ProgressBar(percent / 100.0);
            bar.setMaxWidth(Double.MAX_VALUE);
            card.getChildren().addAll(caption, bar);
        }
        return card;
    }

    /** A card of a side panel with the given rows; a click on it runs the item's action. */
    private VBox listItem(SideItem item, Node... rows) {
        VBox box = new VBox(6, rows);
        for (Node row : rows) {
            if (row instanceof Label text) {
                text.setWrapText(true);
            }
        }
        box.getStyleClass().add("list-item");
        box.setOnMouseClicked(event -> {
            try {
                item.open().go();
            } catch (IOException e) {
                Motion.toast("Could not open the page.", true);
            }
        });
        return box;
    }

    private HBox emptyState(String text) {
        FontIcon icon = new FontIcon("fas-check-circle");
        icon.getStyleClass().add("empty-icon");
        Label message = label(text, "helper-text");
        message.setWrapText(true);
        HBox box = new HBox(10, icon, message);
        box.setAlignment(Pos.CENTER_LEFT);
        return box;
    }

    private static Region growingSpacer() {
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        return spacer;
    }

    // ------------------------------------------------------------------ navigation

    /** Opens the modal Goal Status window of a goal; the page is redrawn when it is closed. */
    private void openStatus(Goal goal) {
        try {
            Main.showGoalStatusWindow(goal, this::refresh);
        } catch (IOException e) {
            Motion.toast("Could not open the goal status.", true);
        }
    }

    private void openMilestones(Goal goal) throws IOException {
        if (goal != null) {
            Main.showMilestoneListPage(goal);
        }
    }

    // ------------------------------------------------------------------ layout

    /** Four summary cards in a row, or two by two when the page is narrow. */
    private void layoutCards(double width) {
        if (width <= 0) {
            return;
        }
        int columns = width >= 720 ? 4 : 2;
        // one pixel less than the exact share, so rounding can never push the last card into a new row
        double each = Math.floor((width - kpiFlow.getHgap() * (columns - 1) - 1) / columns);
        for (Node card : kpiFlow.getChildren()) {
            ((Region) card).setPrefWidth(each);
        }
    }

    /** Side panels next to the table, or below it when the page is narrow. */
    private void layoutMain(double width) {
        boolean narrow = width < 940;
        GridPane.setColumnIndex(sidePane, narrow ? 0 : 1);
        GridPane.setRowIndex(sidePane, narrow ? 1 : 0);
        sideColumn.setMinWidth(narrow ? 0 : 340);
        sideColumn.setPrefWidth(narrow ? 0 : 340);
        sideColumn.setMaxWidth(narrow ? 0 : 340);
        mainGrid.setHgap(narrow ? 0 : 20);
    }

    // ------------------------------------------------------------------ small helpers

    private static Label label(String text, String... styleClasses) {
        Label label = new Label(text);
        label.getStyleClass().addAll(styleClasses);
        return label;
    }
}

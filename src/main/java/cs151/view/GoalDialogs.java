package cs151.view;

import cs151.application.Main;
import cs151.model.GoalDeletionImpact;
import cs151.model.Goal;
import cs151.model.GoalStatus;
import cs151.model.MilestoneStatus;
import cs151.model.Milestone;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import org.kordamp.ikonli.javafx.FontIcon;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;

/** The two pop-up cards of the Goals page: goal details (read only) and the delete confirmation. */
public final class GoalDialogs {

    private GoalDialogs() {
    }

    /** Read-only details of a goal with its milestones; buttons lead to editing or to the milestone list. */
    public static void showDetails(Goal goal, List<Milestone> milestones, Runnable onEdit, Runnable onViewMilestones) {
        Button close = iconButton("fas-times");
        close.setOnAction(event -> Main.hideOverlay());

        Label name = new Label(goal.getName());
        name.getStyleClass().add("dialog-title");
        name.setWrapText(true);

        HBox pills = new HBox(8,
                Pills.pill(goal.getCategory().label(), Pills.categoryStyle(goal.getCategory().label())),
                Pills.statusPill(goal.getStatus().label()));
        pills.setAlignment(Pos.CENTER_LEFT);

        VBox titleBox = new VBox(8, pills, name);
        HBox.setHgrow(titleBox, Priority.ALWAYS);
        HBox header = new HBox(12, titleBox, close);
        header.setAlignment(Pos.TOP_LEFT);

        String descriptionText = goal.getDescription() == null || goal.getDescription().isBlank()
                ? "No description." : goal.getDescription();
        Label description = new Label(descriptionText);
        description.getStyleClass().add("page-subtitle");
        description.setWrapText(true);

        // target date, created, progress
        long days = ChronoUnit.DAYS.between(LocalDate.now(), goal.getTargetDate());
        String remaining = goal.getStatus() == GoalStatus.COMPLETED ? "Completed"
                : days >= 0 ? days + " days remaining" : Math.abs(days) + " days overdue";
        VBox target = infoBlock("TARGET DATE", goal.getTargetDate().toString(), remaining);
        VBox created = infoBlock("CREATED", goal.getCreationDate() == null ? "" : goal.getCreationDate().toString(), "");

        Label percent = new Label(goal.getProgress() + "%");
        boolean done = goal.getProgress() >= 100;
        percent.getStyleClass().addAll("progress-percent", done ? "progress-percent-ok" : "progress-percent-main");
        ProgressBar bar = new ProgressBar(goal.getProgress() / 100.0);
        bar.setMaxWidth(Double.MAX_VALUE);
        if (done) {
            bar.getStyleClass().add("bar-ok");
        }
        Label progressCaption = new Label("PROGRESS");
        progressCaption.getStyleClass().add("eyebrow");
        VBox progress = new VBox(6, progressCaption, percent, bar);
        HBox.setHgrow(progress, Priority.ALWAYS);

        HBox facts = new HBox(28, target, created, progress);
        facts.getStyleClass().add("dialog-facts");

        // milestones
        long doneCount = milestones.stream().filter(m -> m.getStatus() == MilestoneStatus.COMPLETED).count();
        Label milestoneTitle = new Label("Milestones  (" + doneCount + " / " + milestones.size() + " done)");
        milestoneTitle.getStyleClass().add("section-title");

        VBox list = new VBox(8);
        if (milestones.isEmpty()) {
            Label none = new Label("This goal has no milestones yet.");
            none.getStyleClass().add("helper-text");
            list.getChildren().add(none);
        }
        for (Milestone milestone : milestones) {
            boolean complete = milestone.getStatus() == MilestoneStatus.COMPLETED;
            FontIcon icon = new FontIcon(complete ? "fas-check-circle" : "far-circle");
            icon.getStyleClass().add(complete ? "stored-icon" : "date-icon");
            Label milestoneName = new Label(milestone.getMilestoneName());
            milestoneName.getStyleClass().add("cell-title");
            Label date = new Label(milestone.getTargetDate().toString());
            date.getStyleClass().add("cell-sub");
            Region spacer = new Region();
            HBox.setHgrow(spacer, Priority.ALWAYS);
            HBox row = new HBox(10, icon, milestoneName, spacer, date, Pills.statusPill(milestone.getStatus().label()));
            row.setAlignment(Pos.CENTER_LEFT);
            row.getStyleClass().add("dialog-row");
            list.getChildren().add(row);
        }
        javafx.scene.control.ScrollPane listScroll = new javafx.scene.control.ScrollPane(list);
        listScroll.setFitToWidth(true);
        listScroll.setHbarPolicy(javafx.scene.control.ScrollPane.ScrollBarPolicy.NEVER);
        listScroll.getStyleClass().add("dialog-scroll");
        listScroll.setPrefViewportHeight(Math.min(200, 44 * Math.max(1, milestones.size())));

        // buttons
        Button edit = textButton("Edit goal", "fas-pen", "secondary-button");
        edit.setOnAction(event -> {
            Main.hideOverlay();
            onEdit.run();
        });
        Button viewMilestones = textButton("View Milestones", "fas-list-ul", "secondary-button");
        viewMilestones.setOnAction(event -> {
            Main.hideOverlay();
            onViewMilestones.run();
        });
        Button closeButton = textButton("Close", null, "primary-button");
        closeButton.setOnAction(event -> Main.hideOverlay());
        Region footerSpacer = new Region();
        HBox.setHgrow(footerSpacer, Priority.ALWAYS);
        HBox footer = new HBox(10, edit, viewMilestones, footerSpacer, closeButton);
        footer.setAlignment(Pos.CENTER_RIGHT);

        VBox card = new VBox(18, header, description, facts, milestoneTitle, listScroll, footer);
        card.getStyleClass().add("dialog-card");
        card.setMaxWidth(620);
        card.setMaxHeight(Region.USE_PREF_SIZE);
        Main.showOverlay(card);
    }

    /** "Delete this goal?" confirmation; {@code onConfirm} runs only if the user presses Delete. */
    public static void confirmDelete(Goal goal, GoalDeletionImpact impact, Runnable onConfirm) {
        FontIcon trash = new FontIcon("fas-trash");
        trash.getStyleClass().add("danger-icon");
        Label badge = new Label();
        badge.setGraphic(trash);
        badge.getStyleClass().add("danger-badge");

        Label title = new Label("Delete this goal?");
        title.getStyleClass().add("dialog-title");

        Label text = new Label("\"" + goal.getName() + "\" and all of its linked data will be permanently deleted: "
                + count(impact.milestones(), "milestone") + ", "
                + count(impact.tasks(), "task") + " and "
                + count(impact.progresses(), "progress entry", "progress entries")
                + ". This cannot be undone.");
        text.getStyleClass().add("page-subtitle");
        text.setWrapText(true);

        Button cancel = textButton("Cancel", null, "secondary-button");
        cancel.setOnAction(event -> Main.hideOverlay());
        Button delete = textButton("Delete goal", "fas-trash", "danger-button");
        delete.setOnAction(event -> {
            Main.hideOverlay();
            onConfirm.run();
        });
        HBox buttons = new HBox(10, cancel, delete);
        buttons.setAlignment(Pos.CENTER_RIGHT);

        VBox body = new VBox(8, title, text);
        HBox top = new HBox(16, badge, body);
        top.setAlignment(Pos.TOP_LEFT);
        HBox.setHgrow(body, Priority.ALWAYS);

        VBox card = new VBox(22, top, buttons);
        card.getStyleClass().add("dialog-card");
        card.setMaxWidth(480);
        card.setMaxHeight(Region.USE_PREF_SIZE);
        Main.showOverlay(card);
    }

    /**
     * A general "are you sure?" pop-up for a destructive action (used by Settings); {@code onConfirm} runs only
     * if the user presses the red button.
     */
    public static void confirmDanger(String title, String message, String confirmText, Runnable onConfirm) {
        FontIcon icon = new FontIcon("fas-exclamation-triangle");
        icon.getStyleClass().add("danger-icon");
        Label badge = new Label();
        badge.setGraphic(icon);
        badge.getStyleClass().add("danger-badge");

        Label heading = new Label(title);
        heading.getStyleClass().add("dialog-title");
        Label text = new Label(message);
        text.getStyleClass().add("page-subtitle");
        text.setWrapText(true);

        Button cancel = textButton("Cancel", null, "secondary-button");
        cancel.setOnAction(event -> Main.hideOverlay());
        Button confirm = textButton(confirmText, null, "danger-button");
        confirm.setOnAction(event -> {
            Main.hideOverlay();
            onConfirm.run();
        });
        HBox buttons = new HBox(10, cancel, confirm);
        buttons.setAlignment(Pos.CENTER_RIGHT);

        VBox body = new VBox(8, heading, text);
        HBox top = new HBox(16, badge, body);
        top.setAlignment(Pos.TOP_LEFT);
        HBox.setHgrow(body, Priority.ALWAYS);

        VBox card = new VBox(22, top, buttons);
        card.getStyleClass().add("dialog-card");
        card.setMaxWidth(480);
        card.setMaxHeight(Region.USE_PREF_SIZE);
        Main.showOverlay(card);
    }

    /** The "Keyboard shortcuts" card (Ctrl+/ or the Help item of the sidebar). */
    public static void showShortcuts() {
        String key = WindowChrome.isMac() ? "⌘" : "Ctrl";
        String[][] shortcuts = {
                {"Search goals, milestones and tasks", key + " K"},
                {"New goal", key + " N"},
                {"Home", key + " 1"},
                {"Dashboard", key + " 2"},
                {"Goals", key + " 3"},
                {"Settings", key + " ,"},
                {"Show this list", key + " /"},
        };

        Label title = new Label("Keyboard shortcuts");
        title.getStyleClass().add("dialog-title");
        Label sub = new Label("Quick ways to move around My Goal Tracker.");
        sub.getStyleClass().add("page-subtitle");

        VBox rows = new VBox(2);
        for (String[] shortcut : shortcuts) {
            Label action = new Label(shortcut[0]);
            action.getStyleClass().add("cell-title");
            Region spacer = new Region();
            HBox.setHgrow(spacer, Priority.ALWAYS);
            Label keys = new Label(shortcut[1]);
            keys.getStyleClass().add("kbd-hint");
            HBox row = new HBox(10, action, spacer, keys);
            row.setAlignment(Pos.CENTER_LEFT);
            row.getStyleClass().add("shortcut-row");
            rows.getChildren().add(row);
        }

        Button close = textButton("Close", null, "primary-button");
        close.setOnAction(event -> Main.hideOverlay());
        HBox buttons = new HBox(close);
        buttons.setAlignment(Pos.CENTER_RIGHT);

        VBox card = new VBox(14, new VBox(4, title, sub), rows, buttons);
        card.getStyleClass().add("dialog-card");
        card.setMaxWidth(440);
        card.setMaxHeight(Region.USE_PREF_SIZE);
        Main.showOverlay(card);
    }

    /** The "About" card with the logo (user menu in the top bar). */
    public static void showAbout() {
        Label name = new Label("My Goal Tracker");
        name.getStyleClass().add("dialog-title");
        Label version = new Label("Desktop v1.0");
        version.getStyleClass().add("brand-sub");
        Label text = new Label("A personal goal planner: goals, milestones, tasks and progress, saved on this computer "
                + "in a local SQLite database. Made for SJSU CS 151.");
        text.getStyleClass().add("page-subtitle");
        text.setWrapText(true);
        text.setAlignment(Pos.CENTER);
        text.setTextAlignment(javafx.scene.text.TextAlignment.CENTER);

        Button close = textButton("Close", null, "primary-button");
        close.setOnAction(event -> Main.hideOverlay());

        VBox card = new VBox(12, BrandLogo.node(64), new VBox(2, name, version), text, close);
        ((VBox) card.getChildren().get(1)).setAlignment(Pos.CENTER);
        card.setAlignment(Pos.CENTER);
        card.getStyleClass().add("dialog-card");
        card.setMaxWidth(400);
        card.setMaxHeight(Region.USE_PREF_SIZE);
        Main.showOverlay(card);
    }

    /** "1 milestone" / "3 milestones". */
    private static String count(int number, String singular) {
        return count(number, singular, singular + "s");
    }

    private static String count(int number, String singular, String plural) {
        return number + " " + (number == 1 ? singular : plural);
    }

    private static VBox infoBlock(String caption, String value, String sub) {
        Label c = new Label(caption);
        c.getStyleClass().add("eyebrow");
        Label v = new Label(value);
        v.getStyleClass().add("cell-title");
        VBox box = new VBox(6, c, v);
        if (!sub.isEmpty()) {
            Label s = new Label(sub);
            s.getStyleClass().add("cell-sub");
            box.getChildren().add(s);
        }
        return box;
    }

    private static Button iconButton(String icon) {
        Button button = new Button();
        button.setGraphic(new FontIcon(icon));
        button.getStyleClass().add("icon-button");
        button.setFocusTraversable(false);
        return button;
    }

    private static Button textButton(String text, String icon, String styleClass) {
        Button button = new Button(text);
        if (icon != null) {
            button.setGraphic(new FontIcon(icon));
            button.setGraphicTextGap(8);
        }
        button.getStyleClass().add(styleClass);
        button.setMinWidth(Region.USE_PREF_SIZE);
        return button;
    }
}

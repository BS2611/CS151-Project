package cs151.view;

import javafx.animation.FadeTransition;
import javafx.animation.Interpolator;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.ParallelTransition;
import javafx.animation.PauseTransition;
import javafx.animation.RotateTransition;
import javafx.animation.ScaleTransition;
import javafx.animation.SequentialTransition;
import javafx.animation.Timeline;
import javafx.animation.TranslateTransition;
import javafx.event.EventTarget;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;
import javafx.util.Duration;
import java.util.Random;
import java.util.function.DoubleConsumer;
import org.kordamp.ikonli.javafx.FontIcon;

/** Small, quick animations used across the pages: button press, card hover, page transition, spin, shake and toasts. */
public final class Motion {

    private static final String MOTION_KEY = "motion.transition";
    private static VBox toastLayer;
    private static Pane confettiLayer;
    private static boolean animationsEnabled = true;
    private static final Random RANDOM = new Random();
    private static final String[] CONFETTI_COLOURS =
            {"#4F46E5", "#10B981", "#F59E0B", "#EF4444", "#06B6D4", "#EC4899"};

    private Motion() {
    }

    /** Registers the (non-interactive) layer in which toasts appear. */
    public static void setToastLayer(VBox layer) {
        toastLayer = layer;
    }

    /** Registers the transparent layer the confetti falls in. */
    public static void setConfettiLayer(Pane layer) {
        confettiLayer = layer;
    }

    /** Turns the decorative animations (page fades, count-ups, confetti, hover lifts) on or off (a Settings option). */
    public static void setAnimationsEnabled(boolean enabled) {
        animationsEnabled = enabled;
    }

    public static boolean isAnimationsEnabled() {
        return animationsEnabled;
    }

    /**
     * Installs scene-wide mouse filters so every button, chip, nav item and card gets a press effect and
     * cards lift when hovered, without having to touch each control.
     */
    public static void install(Scene scene) {
        scene.addEventFilter(MouseEvent.MOUSE_PRESSED, event -> {
            Node node = motionNode(event.getTarget(), false);
            if (node != null) {
                scaleTo(node, 0.97, 80);
            }
        });
        scene.addEventFilter(MouseEvent.MOUSE_RELEASED, event -> {
            Node node = motionNode(event.getTarget(), false);
            if (node != null) {
                scaleTo(node, 1.0, 120);
            }
        });
        scene.addEventFilter(MouseEvent.MOUSE_ENTERED_TARGET, event -> {
            if (animationsEnabled && event.getTarget() instanceof Node target
                    && target.getStyleClass().contains("action-card")) {
                liftTo(target, -3, 140);
            }
        });
        scene.addEventFilter(MouseEvent.MOUSE_EXITED_TARGET, event -> {
            if (event.getTarget() instanceof Node target) {
                if (target.getStyleClass().contains("action-card")) {
                    liftTo(target, 0, 140);
                }
                if (isPressable(target)) {
                    scaleTo(target, 1.0, 120);
                }
            }
        });
    }

    /** Fades a freshly shown page in and slides its content area up a little. */
    public static void pageIn(Parent page) {
        if (!animationsEnabled) {
            page.setOpacity(1);
            return;
        }
        page.setOpacity(0);
        FadeTransition fade = new FadeTransition(Duration.millis(200), page);
        fade.setToValue(1);

        ParallelTransition both = new ParallelTransition(fade);
        if (page instanceof Pane pane && pane.getChildren().size() > 1) {
            Node content = pane.getChildren().get(1);
            content.setTranslateY(14);
            TranslateTransition slide = new TranslateTransition(Duration.millis(240), content);
            slide.setToY(0);
            slide.setInterpolator(Interpolator.EASE_OUT);
            both.getChildren().add(slide);
        }
        both.play();
    }

    /** Fades the dimmed overlay in and lets its card grow in slightly. */
    public static void popIn(Node overlay, Node card) {
        if (!animationsEnabled) {
            overlay.setOpacity(1);
            return;
        }
        overlay.setOpacity(0);
        card.setScaleX(0.96);
        card.setScaleY(0.96);
        FadeTransition fade = new FadeTransition(Duration.millis(160), overlay);
        fade.setToValue(1);
        ScaleTransition scale = new ScaleTransition(Duration.millis(200), card);
        scale.setToX(1);
        scale.setToY(1);
        scale.setInterpolator(Interpolator.EASE_OUT);
        new ParallelTransition(fade, scale).play();
    }

    /** Counts a number up from 0 to {@code target} in the label ("32" + "%" shows 0%, 1%, ... 32%). */
    public static void countUp(Label label, int target, String suffix) {
        if (!animationsEnabled || target <= 0) {
            label.setText(target + suffix);
            return;
        }
        label.setText("0" + suffix);
        animate(650, fraction -> label.setText(Math.round(fraction * target) + suffix));
    }

    /** Lets a progress bar grow from empty to its value. */
    public static void growBar(ProgressBar bar, double value) {
        if (!animationsEnabled || value <= 0) {
            bar.setProgress(value);
            return;
        }
        bar.setProgress(0);
        animate(700, fraction -> bar.setProgress(value * fraction));
    }

    /** Runs {@code step} with a value that eases from 0 to 1 over the given time (and ends exactly on 1). */
    public static void animate(double millis, DoubleConsumer step) {
        if (!animationsEnabled) {
            step.accept(1);
            return;
        }
        javafx.beans.property.SimpleDoubleProperty fraction = new javafx.beans.property.SimpleDoubleProperty(0);
        fraction.addListener((observable, old, value) -> step.accept(value.doubleValue()));
        Timeline timeline = new Timeline(
                new KeyFrame(Duration.ZERO, new KeyValue(fraction, 0)),
                new KeyFrame(Duration.millis(millis), new KeyValue(fraction, 1, Interpolator.EASE_OUT)));
        timeline.play();
    }

    /** A short shower of coloured paper over the window (a goal was completed). */
    public static void confetti() {
        if (!animationsEnabled || confettiLayer == null || confettiLayer.getWidth() <= 0) {
            return;
        }
        double width = confettiLayer.getWidth();
        double height = confettiLayer.getHeight();
        for (int i = 0; i < 46; i++) {
            Rectangle piece = new Rectangle(7 + RANDOM.nextInt(5), 4 + RANDOM.nextInt(4));
            piece.setFill(Color.web(CONFETTI_COLOURS[RANDOM.nextInt(CONFETTI_COLOURS.length)]));
            piece.setArcWidth(2);
            piece.setArcHeight(2);
            piece.setLayoutX(width * (0.2 + 0.6 * RANDOM.nextDouble()));
            piece.setLayoutY(-12);
            piece.setRotate(RANDOM.nextInt(360));
            confettiLayer.getChildren().add(piece);

            double drift = (RANDOM.nextDouble() - 0.5) * 360;
            double fall = height * (0.55 + 0.4 * RANDOM.nextDouble());
            double time = 1100 + RANDOM.nextInt(700);
            Timeline fallLine = new Timeline(new KeyFrame(Duration.millis(time),
                    new KeyValue(piece.translateYProperty(), fall, Interpolator.EASE_IN),
                    new KeyValue(piece.translateXProperty(), drift, Interpolator.EASE_OUT),
                    new KeyValue(piece.rotateProperty(), piece.getRotate() + 360 * (RANDOM.nextBoolean() ? 1 : -1)),
                    new KeyValue(piece.opacityProperty(), 0, Interpolator.EASE_IN)));
            fallLine.setDelay(Duration.millis(RANDOM.nextInt(260)));
            fallLine.setOnFinished(event -> confettiLayer.getChildren().remove(piece));
            fallLine.play();
        }
    }

    /** Spins a node once (used for the refresh icon). */
    public static void spin(Node node) {
        node.setRotate(0);
        RotateTransition spin = new RotateTransition(Duration.millis(550), node);
        spin.setToAngle(360);
        spin.setInterpolator(Interpolator.EASE_BOTH);
        spin.setOnFinished(event -> node.setRotate(0));
        spin.play();
    }

    /** Fades a node from slightly transparent back to fully visible. */
    public static void refreshFade(Node node) {
        node.setOpacity(0.35);
        FadeTransition fade = new FadeTransition(Duration.millis(380), node);
        fade.setToValue(1);
        fade.play();
    }

    /** Quick left-right shake to say "that did not work". */
    public static void shake(Node node) {
        TranslateTransition a = new TranslateTransition(Duration.millis(60), node);
        a.setFromX(0);
        a.setToX(-7);
        TranslateTransition b = new TranslateTransition(Duration.millis(90), node);
        b.setToX(7);
        TranslateTransition c = new TranslateTransition(Duration.millis(90), node);
        c.setToX(-4);
        TranslateTransition d = new TranslateTransition(Duration.millis(60), node);
        d.setToX(0);
        new SequentialTransition(a, b, c, d).play();
    }

    /** Shows a small message card in the top-right corner that slides in and removes itself after a moment. */
    public static void toast(String message, boolean error) {
        if (toastLayer == null) {
            return;
        }
        Label text = new Label(message);
        text.getStyleClass().add("toast-text");
        text.setWrapText(true);
        text.setMaxWidth(320);

        Label mark = new Label(error ? "!" : "✓");
        mark.getStyleClass().addAll("toast-mark", error ? "toast-mark-error" : "toast-mark-ok");

        HBox toast = new HBox(10, mark, text);
        toast.getStyleClass().add("toast");
        toast.setMaxWidth(HBox.USE_PREF_SIZE);
        toast.setOpacity(0);
        toast.setTranslateX(40);
        toastLayer.getChildren().add(toast);

        FadeTransition in = new FadeTransition(Duration.millis(180), toast);
        in.setToValue(1);
        TranslateTransition slide = new TranslateTransition(Duration.millis(220), toast);
        slide.setToX(0);
        slide.setInterpolator(Interpolator.EASE_OUT);
        PauseTransition stay = new PauseTransition(Duration.millis(2600));
        FadeTransition out = new FadeTransition(Duration.millis(260), toast);
        out.setToValue(0);

        SequentialTransition all = new SequentialTransition(new ParallelTransition(in, slide), stay, out);
        all.setOnFinished(event -> toastLayer.getChildren().remove(toast));
        all.play();
    }

    // ------------------------------------------------------------------ helpers

    private static boolean isPressable(Node node) {
        var classes = node.getStyleClass();
        return classes.contains("primary-button") || classes.contains("secondary-button") || classes.contains("chip")
                || classes.contains("page-button") || classes.contains("nav-item") || classes.contains("action-card");
    }

    /** Walks up from the clicked node to the nearest button/chip/card that should animate. */
    private static Node motionNode(EventTarget target, boolean unused) {
        Node node = target instanceof Node n ? n : null;
        while (node != null) {
            if (isPressable(node) && !node.getStyleClass().contains("action-card")) {
                return node;
            }
            node = node.getParent();
        }
        return null;
    }

    private static void scaleTo(Node node, double scale, double millis) {
        stopPrevious(node);
        ScaleTransition transition = new ScaleTransition(Duration.millis(millis), node);
        transition.setToX(scale);
        transition.setToY(scale);
        node.getProperties().put(MOTION_KEY, transition);
        transition.play();
    }

    private static void liftTo(Node node, double y, double millis) {
        TranslateTransition transition = new TranslateTransition(Duration.millis(millis), node);
        transition.setToY(y);
        transition.setInterpolator(Interpolator.EASE_OUT);
        transition.play();
    }

    private static void stopPrevious(Node node) {
        Object previous = node.getProperties().get(MOTION_KEY);
        if (previous instanceof ScaleTransition running) {
            running.stop();
        }
    }
}

package cs151.view;

import javafx.scene.Group;
import javafx.scene.Node;
import javafx.scene.SnapshotParameters;
import javafx.scene.image.Image;
import javafx.scene.image.WritableImage;
import javafx.scene.paint.Color;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.LinearGradient;
import javafx.scene.paint.Stop;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Line;
import javafx.scene.shape.Rectangle;
import javafx.scene.shape.StrokeLineCap;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

/**
 * The "My Goal Tracker" logo from the Figma design: an indigo rounded square with a target (a blue ring, a green
 * ring, a bright centre and four cross-hair ticks). It is drawn with shapes, so it stays sharp at every size
 * (sidebar, About card, window and task bar icon) and does not need an image file.
 */
public final class BrandLogo {

    /** Sizes of the window icon (the task bar uses the one that fits best). */
    public static final int[] ICON_SIZES = {16, 32, 48, 64, 128, 256};

    private BrandLogo() {
    }

    /**
     * The window icon in every size: the bundled {@code app-icon-N.png} files (the base of the app, sent to the
     * operating system by {@code Stage.getIcons()}), or the logo drawn on the fly when a file is missing.
     */
    public static List<Image> icons() {
        List<Image> icons = new ArrayList<>();
        for (int size : ICON_SIZES) {
            Image icon = null;
            try (InputStream in = BrandLogo.class.getResourceAsStream("/cs151/view/icons/app-icon-" + size + ".png")) {
                if (in != null) {
                    icon = new Image(in);
                }
            } catch (IOException ignored) {
                // draw it instead
            }
            icons.add(icon == null || icon.isError() ? image(size) : icon);
        }
        return icons;
    }

    /** The logo as a node of {@code size} x {@code size} pixels. */
    public static Node node(double size) {
        double centre = size / 2;

        Rectangle tile = new Rectangle(size, size);
        tile.setArcWidth(size * 0.5);
        tile.setArcHeight(size * 0.5);
        tile.setFill(new LinearGradient(0, 0, 1, 1, true, CycleMethod.NO_CYCLE,
                new Stop(0, Color.web("#6D63F2")), new Stop(1, Color.web("#4338CA"))));

        Circle outer = ring(centre, size * 0.355, size * 0.045, Color.web("#FFFFFF", 0.55));
        Circle green = ring(centre, size * 0.255, size * 0.085, Color.web("#2DD4A7"));
        Circle blue = new Circle(centre, centre, size * 0.145, Color.web("#3B82F6"));
        Circle core = new Circle(centre, centre, size * 0.065, Color.WHITE);

        Group group = new Group(tile, outer, green, blue, core);
        double inner = size * 0.275;
        double tip = size * 0.43;
        group.getChildren().addAll(
                tick(centre, centre - tip, centre, centre - inner, size),
                tick(centre, centre + inner, centre, centre + tip, size),
                tick(centre - tip, centre, centre - inner, centre, size),
                tick(centre + inner, centre, centre + tip, centre, size));
        return group;
    }

    /** The logo rendered as an image with a transparent background (for the window icon). */
    public static Image image(int size) {
        SnapshotParameters parameters = new SnapshotParameters();
        parameters.setFill(Color.TRANSPARENT);
        return node(size).snapshot(parameters, new WritableImage(size, size));
    }

    private static Circle ring(double centre, double radius, double width, Color colour) {
        Circle circle = new Circle(centre, centre, radius);
        circle.setFill(Color.TRANSPARENT);
        circle.setStroke(colour);
        circle.setStrokeWidth(width);
        return circle;
    }

    private static Line tick(double x1, double y1, double x2, double y2, double size) {
        Line line = new Line(x1, y1, x2, y2);
        line.setStroke(Color.web("#FFFFFF", 0.9));
        line.setStrokeWidth(Math.max(1, size * 0.04));
        line.setStrokeLineCap(StrokeLineCap.ROUND);
        return line;
    }
}

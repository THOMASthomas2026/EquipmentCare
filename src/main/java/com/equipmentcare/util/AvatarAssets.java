package com.equipmentcare.util;

import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;

import java.util.Locale;

/** Shared real-photo avatar rendering for accounts that have no uploaded photo yet. */
public final class AvatarAssets {

    private static final int PORTRAIT_COUNT = 10;

    private AvatarAssets() {
    }

    /**
     * Returns a deterministic local portrait for a name, with a monogram fallback if an asset is missing.
     * The same person therefore keeps the same photo across every table and dashboard.
     */
    public static StackPane createAvatar(String fullName, double diameter) {
        double radius = diameter / 2.0;
        String safeName = fullName == null ? "" : fullName.trim().toLowerCase(Locale.ROOT);
        int portraitNumber = Math.floorMod(safeName.hashCode(), PORTRAIT_COUNT) + 1;
        String resource = String.format(Locale.ROOT,
                "/com/equipmentcare/assets/portraits/portrait-%02d.jpg", portraitNumber);

        try {
            var url = AvatarAssets.class.getResource(resource);
            if (url != null) {
                Image image = new Image(url.toExternalForm(), diameter * 2.0, diameter * 2.0,
                        true, true, false);
                if (!image.isError() && image.getWidth() > 0) {
                    ImageView view = new ImageView(image);
                    view.setFitWidth(diameter);
                    view.setFitHeight(diameter);
                    view.setPreserveRatio(false);
                    view.setSmooth(true);
                    view.setClip(new Circle(radius, radius, radius));
                    return wrap(view, diameter);
                }
            }
        } catch (RuntimeException ignored) {
            // Fall through to a usable monogram if JavaFX cannot load an asset.
        }

        Circle background = new Circle(radius, Color.web("#173B29"));
        background.setStroke(Color.web("#B09A70"));
        background.setStrokeWidth(Math.max(1.2, diameter * 0.04));
        Label initials = new Label(initials(fullName));
        initials.setTextFill(Color.WHITE);
        initials.setFont(Font.font("Segoe UI", FontWeight.BOLD, Math.max(10, diameter * 0.34)));
        return wrap(new StackPane(background, initials), diameter);
    }

    private static StackPane wrap(javafx.scene.Node content, double diameter) {
        double radius = diameter / 2.0;
        Circle ring = new Circle(radius, Color.TRANSPARENT);
        ring.setStroke(Color.web("#B09A70"));
        ring.setStrokeWidth(Math.max(1.2, diameter * 0.04));
        StackPane result = new StackPane(content, ring);
        result.setMinSize(diameter, diameter);
        result.setPrefSize(diameter, diameter);
        result.setMaxSize(diameter, diameter);
        return result;
    }

    private static String initials(String fullName) {
        if (fullName == null || fullName.isBlank()) {
            return "EC";
        }
        String[] parts = fullName.trim().split("\\s+");
        if (parts.length == 1) {
            return parts[0].substring(0, Math.min(2, parts[0].length())).toUpperCase(Locale.ROOT);
        }
        return ("" + parts[0].charAt(0) + parts[parts.length - 1].charAt(0)).toUpperCase(Locale.ROOT);
    }
}

/**
 * Copyright 2026 autumo GmbH, Michael Gasche.
 * All Rights Reserved.
 *
 * NOTICE: All information contained herein is, and remains
 * the property of autumo GmbH The intellectual and technical
 * concepts contained herein are proprietary to autumo GmbH
 * and are protected by trade secret or copyright law.
 *
 * Dissemination of this information or reproduction of this material
 * is strictly forbidden unless prior written permission is obtained
 * from autumo GmbH.
 */
package ch.autumo.ui.fx.control;

import java.net.URL;

import javafx.geometry.Insets;
import javafx.geometry.Rectangle2D;
import javafx.scene.control.TextField;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.image.PixelReader;

/**
 * A read-only style text field that shows an image (e.g. a country flag)
 * inside the field, directly in front of the text.
 *
 * <p>The image is a child of the text field itself, not an external node in a
 * surrounding layout. The text is shifted to the right by adjusting the field's
 * padding, so the image and the text never overlap and the field keeps its
 * regular look (border, background, selection, ...).</p>
 *
 * <p>Usage:</p>
 *
 * <pre>
 * final FlagTextField field = new FlagTextField();
 * field.setText("Germany");
 * field.setFlagResource("/ch/autumo/ui/icons/flags/Germany.png");
 * </pre>
 */
public class FlagTextField extends TextField {

    /** Visible height of the embedded image; the width follows the image's aspect ratio. */
    private static final double FLAG_HEIGHT = 12.0;
    /** Gap between the image and the text. */
    private static final double FLAG_GAP = 4.0;
    /** Alpha threshold below which a pixel counts as transparent. */
    private static final double ALPHA_THRESHOLD = 0.06;

    private final ImageView flagView = new ImageView();

    /** Padding of the field before the image was applied. */
    private Insets basePadding = null;
    /** Whether the left padding currently reserves space for the image. */
    private boolean flagPaddingApplied = false;

    /**
     * Create an empty flag text field.
     */
    public FlagTextField() {
        super();
        init();
    }

    /**
     * Create a flag text field with an initial text.
     *
     * @param text initial text
     */
    public FlagTextField(String text) {
        super(text);
        init();
    }

    /**
     * Initialize the embedded image view.
     */
    private void init() {
        flagView.setManaged(false);
        flagView.setPreserveRatio(true);
        flagView.setFitHeight(FLAG_HEIGHT);
        flagView.setVisible(false);
        // The image is an unmanaged child of the text field; it is positioned
        // manually in layoutChildren() below.
        getChildren().add(flagView);
    }

    /**
     * Set the image shown in front of the text. Passing {@code null} removes it.
     *
     * @param image image to show, or {@code null}
     */
    public void setFlag(Image image) {
        flagView.setImage(image);
        flagView.setViewport(image != null ? contentViewport(image) : null);
        flagView.setVisible(image != null);
        // The original padding is only known once CSS (and therefore the skin)
        // has been applied; otherwise the default padding is still empty.
        if (getSkin() != null)
            applyPadding();
        requestLayout();
    }

    /**
     * Set the image shown in front of the text from a classpath resource.
     * A missing or unreadable resource simply removes the image.
     *
     * @param resourcePath classpath resource path, or {@code null}
     */
    public void setFlagResource(String resourcePath) {
        if (resourcePath == null || resourcePath.isBlank()) {
            setFlag((Image) null);
            return;
        }
        final URL url = FlagTextField.class.getResource(resourcePath);
        final Image image = url != null ? new Image(url.toExternalForm()) : null;
        setFlag(image != null && !image.isError() ? image : null);
    }

    /**
     * Remove the image shown in front of the text.
     */
    public void clearFlag() {
        setFlag((Image) null);
    }

    /**
     * Get the image shown in front of the text.
     *
     * @return image, or {@code null}
     */
    public Image getFlag() {
        return flagView.getImage();
    }

    /**
     * Determine the visible area of an image, so transparent borders do not
     * count towards the image size. This keeps the image aligned with the text
     * inset of the field and the gap to the text exact.
     *
     * @param image image
     * @return viewport covering the visible pixels, or {@code null} if unknown
     */
    private static Rectangle2D contentViewport(Image image) {
        try {
            final PixelReader reader = image.getPixelReader();
            if (reader == null)
                return null;
            final int width = (int) Math.round(image.getWidth());
            final int height = (int) Math.round(image.getHeight());
            int minX = width, minY = height, maxX = -1, maxY = -1;
            for (int y = 0; y < height; y++) {
                for (int x = 0; x < width; x++) {
                    if (reader.getColor(x, y).getOpacity() > ALPHA_THRESHOLD) {
                        minX = Math.min(minX, x);
                        minY = Math.min(minY, y);
                        maxX = Math.max(maxX, x);
                        maxY = Math.max(maxY, y);
                    }
                }
            }
            if (maxX < minX || maxY < minY)
                return null;
            return new Rectangle2D(minX, minY, maxX - minX + 1, maxY - minY + 1);
        } catch (RuntimeException e) {
            // Image not (yet) readable - fall back to the full image.
            return null;
        }
    }

    /**
     * Reserve or release the left padding needed for the image. The image is
     * aligned with the text inset of the field, so it lines up with the text of
     * other fields.
     */
    private void applyPadding() {
        if (basePadding == null)
            basePadding = getPadding();
        if (flagView.getImage() != null) {
            final double imageWidth = flagView.getLayoutBounds().getWidth();
            final double left = basePadding.getLeft() + imageWidth + FLAG_GAP;
            setPadding(new Insets(basePadding.getTop(), basePadding.getRight(),
                    basePadding.getBottom(), left));
            flagPaddingApplied = true;
        } else if (flagPaddingApplied) {
            setPadding(basePadding);
            flagPaddingApplied = false;
        }
    }

    @Override
    protected void layoutChildren() {
        super.layoutChildren();
        if (basePadding == null)
            applyPadding();
        if (flagView.getImage() == null || !flagView.isVisible())
            return;
        final double imageHeight = flagView.getBoundsInLocal().getHeight();
        flagView.relocate(basePadding.getLeft(), Math.max(0, Math.round((getHeight() - imageHeight) / 2.0)));
    }
}

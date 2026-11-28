package com.badbones69.crazycrates.paper.api.objects.gacha.ultimatemenu.mcgui;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

import static com.badbones69.crazycrates.paper.api.objects.gacha.ultimatemenu.mcgui.MenuUtils.log;

/**
 * Paints the final look of a menu: images, then text fields. Buttons are invisible
 * (except for the hover outline / hover image).
 * Knows nothing about editing; an optional {@link MenuController} can paint an overlay on top.
 * <p>
 * Not thread-safe: {@link #render} must be called under the owning {@link MapMenu}'s lock
 * (which {@code MapMenu.redraw()} already does).
 */
final class MenuRenderer {
    private static final int MIN_FONT_SIZE = 6;
    private static final int MAX_FONT_SIZE = 64;

    private static final Color DEFAULT_HOVER_COLOR = new Color(255, 255, 255, 230);
    private static final int HOVER_THICKNESS = 2;

    /**
     * Result of fitting a field's text: font, wrapped lines and their widths.
     * Valid as long as text, width and height are unchanged.
     */
    private record FieldLayout(String text, int width, int height,
                               Font font, FontMetrics metrics, String[] lines, int[] lineWidths) {
        boolean matches(Element f) {
            return width == f.width() && height == f.height() && text.equals(f.text());
        }
    }

    private final BufferedImage image;
    private final Font font;
    private volatile Color hoverColor = DEFAULT_HOVER_COLOR;

    // Element has identity equals/hashCode; weak keys so removed elements are collected.
    private final Map<Element, FieldLayout> layouts = new WeakHashMap<>();

    MenuRenderer(BufferedImage image, Font font) {
        this.image = image;
        this.font = font;
    }

    void setHoverColor(Color color) {
        this.hoverColor = color == null ? DEFAULT_HOVER_COLOR : color;
    }

    /**
     * @param hovered the button under the cursor (gets its hover image and outline), or null
     * @param overlay optional controller painting on top (e.g. the editor)
     */
    void render(List<Element> elements, Element hovered, MenuController overlay) {
        Graphics2D g = image.createGraphics();
        try {
            g.setComposite(AlphaComposite.Clear);
            g.fillRect(0, 0, image.getWidth(), image.getHeight());
            g.setComposite(AlphaComposite.SrcOver);

            for (Element el : elements) {
                if (el.kind() == Element.Kind.IMAGE) g.drawImage(el.image(), el.x(), el.y(), null);
            }

            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_OFF);
            g.setFont(font);
            for (Element el : elements) {
                if (el.kind() == Element.Kind.FIELD) drawField(g, el);
            }

            if (hovered != null) {
                drawHoverImage(g, hovered);
                if (hovered.hoverOutline()) drawHoverOutline(g, hovered);
            }

            if (overlay != null) overlay.paintOverlay(g);
        } finally {
            g.dispose();
        }
    }

    /**
     * The button's hover image, positioned relative to the button's top-left corner.
     */
    private void drawHoverImage(Graphics2D g, Element button) {
        BufferedImage img = button.hoverImage();
        if (img == null) return;
        g.drawImage(img, button.x() + button.hoverOffsetX(), button.y() + button.hoverOffsetY(), null);
    }

    /**
     * A thin outline drawn just inside the button's bounds.
     */
    private void drawHoverOutline(Graphics2D g, Element button) {
        g.setColor(hoverColor);
        for (int i = 0; i < HOVER_THICKNESS; i++) {
            g.drawRect(button.x() + i, button.y() + i, button.width() - 1 - 2 * i, button.height() - 1 - 2 * i);
        }
    }

    /**
     * Draws a solid background and renders the field's text, scaled and wrapped to fit.
     * The fitted font and wrapped lines are cached per field and only recomputed when
     * the text or size changes.
     */
    private void drawField(Graphics2D g, Element f) {
        Shape oldClip = g.getClip();
        Font oldFont = g.getFont();
        try {
            g.setColor(f.background());
            g.fillRect(f.x(), f.y(), f.width(), f.height());

            if (f.text().isEmpty()) {
                layouts.remove(f);
                return;
            }

            FieldLayout layout = layouts.get(f);
            if (layout == null || !layout.matches(f)) {
                layout = computeLayout(g, f);
                layouts.put(f, layout);
            }
            if (layout.lines().length == 0) return; // nothing fits, as before

            FontMetrics fm = layout.metrics();
            g.setFont(layout.font());
            g.setClip(f.x(), f.y(), f.width(), f.height());
            g.setColor(f.textColor());

            int lineHeight = Math.max(1, fm.getHeight());
            int top = f.y() + (f.height() - layout.lines().length * lineHeight) / 2;
            for (int row = 0; row < layout.lines().length; row++) {
                int left = f.x() + (f.width() - layout.lineWidths()[row]) / 2;
                g.drawString(layout.lines()[row], left, top + row * lineHeight + fm.getAscent());
            }
        } catch (Exception e) {
            log("Text field error: " + e);
        } finally {
            g.setClip(oldClip);
            g.setFont(oldFont);
        }
    }

    /**
     * Finds the largest font size (up to the field height) at which the wrapped text fits.
     */
    private FieldLayout computeLayout(Graphics2D g, Element f) {
        String value = f.text();
        int start = Math.clamp(f.height(), MIN_FONT_SIZE, MAX_FONT_SIZE);

        for (int size = start; size >= MIN_FONT_SIZE; size--) {
            Font candidate = font.deriveFont((float) size);
            FontMetrics m = g.getFontMetrics(candidate);
            List<String> wrapped = wrapText(value, f.width(), m);
            if (!wrapped.isEmpty() && wrapped.size() * m.getHeight() <= f.height()) {
                String[] lines = wrapped.toArray(new String[0]);
                int[] widths = new int[lines.length];
                for (int i = 0; i < lines.length; i++) widths[i] = m.stringWidth(lines[i]);
                return new FieldLayout(value, f.width(), f.height(), candidate, m, lines, widths);
            }
        }

        Font minFont = font.deriveFont((float) MIN_FONT_SIZE);
        return new FieldLayout(value, f.width(), f.height(), minFont, g.getFontMetrics(minFont),
                new String[0], new int[0]);
    }

    private List<String> wrapText(String text, int width, FontMetrics fm) {
        List<String> lines = new ArrayList<>();
        String remaining = text;
        while (!remaining.isEmpty()) {
            int end = remaining.length();
            while (end > 0 && fm.stringWidth(remaining.substring(0, end)) > width) end--;
            if (end == 0) {
                end = 1;
            } else if (end < remaining.length() && end > 1) {
                int space = remaining.lastIndexOf(' ', end);
                if (space > 0) end = space;
            }
            lines.add(remaining.substring(0, end));
            remaining = remaining.substring(end).trim();
        }
        return lines;
    }
}
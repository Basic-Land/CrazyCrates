package com.badbones69.crazycrates.paper.api.objects.gacha.ultimatemenu.mcgui;

import com.badbones69.crazycrates.paper.api.objects.gacha.enums.NumberType;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferInt;
import java.util.*;
import java.util.List;

import static com.badbones69.crazycrates.paper.api.objects.gacha.ultimatemenu.mcgui.MenuUtils.log;

final class MenuRenderer {
    private static final int MIN_FONT_SIZE = 6;
    private static final int MAX_FONT_SIZE = 32;
    private static final Color DEFAULT_HOVER_COLOR = new Color(255, 255, 255, 230);
    private static final int HOVER_THICKNESS = 2;

    private record FieldLayout(String text, int width, int height,
                               Font font, FontMetrics metrics, int textWidth) {
        boolean matches(Element f) {
            return width == f.width() && height == f.height() && text.equals(f.text());
        }
    }

    private final BufferedImage image;      // what gets sent to the canvas
    private final BufferedImage base;       // images + fields, no hover/overlay
    private final int[] imageData;
    private final int[] baseData;
    private final int w, h;
    private final Font font;
    private volatile Color hoverColor = DEFAULT_HOVER_COLOR;
    private final Map<Element, FieldLayout> layouts = new WeakHashMap<>();

    // state of the last render
    private int baseSignature;
    private boolean baseValid;
    private Rectangle lastHoverRect;        // region currently painted with hover stuff
    private boolean lastHadOverlay;

    MenuRenderer(BufferedImage image, Font font) {
        this.image = image;
        this.font = font;
        this.w = image.getWidth();
        this.h = image.getHeight();
        this.base = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        this.imageData = ((DataBufferInt) image.getRaster().getDataBuffer()).getData();
        this.baseData = ((DataBufferInt) base.getRaster().getDataBuffer()).getData();
    }

    void setHoverColor(Color color) {
        this.hoverColor = color == null ? DEFAULT_HOVER_COLOR : color;
    }

    /**
     * @return canvas-pixel areas that changed (empty = nothing to send). A single rect covering the
     *         whole image means a full redraw.
     */
    List<Rectangle> render(List<Element> elements, Element hovered, MenuController overlay) {
        List<Rectangle> full = List.of(new Rectangle(0, 0, w, h));

        int sig = signature(elements);
        boolean baseChanged = !baseValid || sig != baseSignature;
        if (baseChanged) {
            paintBase(elements);
            baseSignature = sig;
            baseValid = true;
        }

        // editor overlay paints arbitrary stuff: simple full path
        if (overlay != null || lastHadOverlay) {
            System.arraycopy(baseData, 0, imageData, 0, baseData.length);
            Graphics2D g = image.createGraphics();
            try {
                if (hovered != null) drawHover(g, hovered);
                if (overlay != null) overlay.paintOverlay(g);
            } finally {
                g.dispose();
            }
            lastHadOverlay = overlay != null;
            lastHoverRect = hovered == null ? null : hoverRect(hovered);
            return full;
        }

        if (baseChanged) {
            System.arraycopy(baseData, 0, imageData, 0, baseData.length);
            if (hovered != null) {
                Graphics2D g = image.createGraphics();
                try { drawHover(g, hovered); } finally { g.dispose(); }
            }
            lastHoverRect = hovered == null ? null : hoverRect(hovered);
            return full;
        }

        // hover-only change: restore old and new regions from base, draw new hover
        Rectangle oldRect = lastHoverRect;
        Rectangle newRect = hovered == null ? null : hoverRect(hovered);
        if (oldRect == null && newRect == null) return List.of();

        List<Rectangle> dirty = new ArrayList<>(2);
        if (oldRect != null) dirty.add(oldRect);
        if (newRect != null) {
            if (oldRect != null && oldRect.intersects(newRect)) {
                dirty.set(0, oldRect.union(newRect));      // overlapping: one rect is cheaper
            } else {
                dirty.add(newRect);
            }
        }
        for (Rectangle r : dirty) restore(r);

        if (hovered != null) {
            Graphics2D g = image.createGraphics();
            try { drawHover(g, hovered); } finally { g.dispose(); }
        }
        lastHoverRect = newRect;
        return dirty;
    }

    // ------------------------------------------------------------------ base layer

    private void paintBase(List<Element> elements) {
        Arrays.fill(baseData, 0);
        Graphics2D g = base.createGraphics();
        try {
            for (Element el : elements) {
                if (el.kind() == Element.Kind.IMAGE) g.drawImage(el.image(), el.x(), el.y(), null);
            }
            //g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_OFF);
            g.setFont(font);
            for (Element el : elements) {
                if (el.kind() == Element.Kind.FIELD) drawField(g, el);
            }
        } finally {
            g.dispose();
        }
    }

    /** Cheap hash of everything that affects the base layer (buttons don't). */
    private static int signature(List<Element> elements) {
        int s = 1;
        for (Element e : elements) {
            if (e.kind() == Element.Kind.BUTTON) continue;
            s = 31 * s + e.kind().ordinal();
            s = 31 * s + e.x();
            s = 31 * s + e.y();
            s = 31 * s + e.width();
            s = 31 * s + e.height();
            s = 31 * s + System.identityHashCode(e.image());
            s = 31 * s + Objects.hashCode(e.text());
            s = 31 * s + Objects.hashCode(e.background());
            s = 31 * s + Objects.hashCode(e.textColor());
        }
        return s;
    }

    private void restore(Rectangle r) {
        for (int row = r.y; row < r.y + r.height; row++) {
            int off = row * w + r.x;
            System.arraycopy(baseData, off, imageData, off, r.width);
        }
    }

    // ------------------------------------------------------------------ hover

    private Rectangle hoverRect(Element b) {
        Rectangle r = new Rectangle(b.x(), b.y(), b.width(), b.height());
        BufferedImage img = b.hoverImage();
        if (img != null) {
            r = r.union(new Rectangle(b.x() + b.hoverOffsetX(), b.y() + b.hoverOffsetY(),
                    img.getWidth(), img.getHeight()));
        }
        return r.intersection(new Rectangle(0, 0, w, h));
    }

    private void drawHover(Graphics2D g, Element button) {
        BufferedImage img = button.hoverImage();
        if (img != null) {
            g.drawImage(img, button.x() + button.hoverOffsetX(), button.y() + button.hoverOffsetY(), null);
        }
        if (button.hoverOutline()) {
            g.setColor(hoverColor);
            for (int i = 0; i < HOVER_THICKNESS; i++) {
                g.drawRect(button.x() + i, button.y() + i,
                        button.width() - 1 - 2 * i, button.height() - 1 - 2 * i);
            }
        }
    }

    // ------------------------------------------------------------------ fields (unchanged)

    private void drawField(Graphics2D g, Element f) {
        if (f.numberType() != null) {
            numbers(g, f);
            return;
        }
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

            FontMetrics fm = layout.metrics();
            g.setFont(layout.font());
            g.setClip(f.x(), f.y(), f.width(), f.height());
            g.setColor(f.textColor());

            int left = f.x() + Math.max(0, (f.width() - layout.textWidth()) / 2); // overflow: left-align, clipped
            int top = f.y() + (f.height() - fm.getHeight()) / 2;
            g.drawString(layout.text(), left, top + fm.getAscent());
        } catch (Exception e) {
            log("Text field error: " + e);
        } finally {
            g.setClip(oldClip);
            g.setFont(oldFont);
        }
    }

    private void numbers(Graphics2D g, Element f) {
        Shape oldClip = g.getClip();
        Color oldColor = g.getColor();
        int x = 0;
        try {
            g.clipRect(f.x(), f.y(), f.width(), f.height());
            String text = f.text();
            for (int i = 0; i < text.length(); i++) {
                char c = text.charAt(i);
                BufferedImage dig = MenuUtils.loadImage("test/" + convert(c, f.numberType()), 2);
                if (dig == null) {
                    log("Missing number image for " + c + " in field " + f.name());
                    continue;
                }
                g.drawImage(dig, f.x() + x, f.y(), null);
                x += dig.getWidth() - 1;
            }
            if (x < f.width()) {
                g.setColor(f.background());
                g.fillRect(f.x() + x, f.y(), f.width() - x, f.height());
            }
        } finally {
            g.setClip(oldClip);
            g.setColor(oldColor);
        }
    }

    private String convert(char c, NumberType numberType) {
        return "num" + c + (numberType == NumberType.LEGENDARY_PITY ? "_leg" : "");
    }

    private FieldLayout computeLayout(Graphics2D g, Element f) {
        String value = f.text();
        int start = Math.clamp(f.height(), MIN_FONT_SIZE, MAX_FONT_SIZE);

        Font candidate = null;
        FontMetrics m = null;
        int textWidth = 0;
        for (int size = start; size >= MIN_FONT_SIZE; size--) {
            candidate = font.deriveFont((float) size);
            m = g.getFontMetrics(candidate);
            textWidth = m.stringWidth(value);
            if (textWidth <= f.width() && m.getHeight() <= f.height()) break;
        }
        return new FieldLayout(value, f.width(), f.height(), candidate, m, textWidth);
    }
}
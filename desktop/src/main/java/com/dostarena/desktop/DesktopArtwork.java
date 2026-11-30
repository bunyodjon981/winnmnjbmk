package com.dostarena.desktop;

import com.dostarena.desktop.DesktopCatalog.GameId;
import com.dostarena.desktop.DesktopCatalog.GameInfo;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;

/**
 * Renders tactile tabletop card backgrounds and emblems in Java2D matching Android GameCardArtwork.kt.
 */
public final class DesktopArtwork {

    public static void paintCardArtwork(Graphics2D g2, GameInfo game, int w, int h) {
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);

        BufferedImage bg = game.backdropImage();
        if (bg != null) {
            drawCoverImage(g2, bg, w, h);
        } else {
            g2.setColor(DesktopCatalog.DARK_MAHOGANY);
            g2.fillRect(0, 0, w, h);
        }

        GradientPaint shade = new GradientPaint(
            0f, 0f, new Color(0, 0, 0, 20),
            0f, h, new Color(0, 0, 0, 88)
        );
        g2.setPaint(shade);
        g2.fillRect(0, 0, w, h);

        drawEmblem(g2, game.id, w, h);
    }

    public static void drawCoverImage(Graphics2D g2, BufferedImage img, int w, int h) {
        double scale = Math.max((double) w / img.getWidth(), (double) h / img.getHeight());
        int dw = (int) Math.ceil(img.getWidth() * scale);
        int dh = (int) Math.ceil(img.getHeight() * scale);
        int dx = (w - dw) / 2;
        int dy = (h - dh) / 2;
        g2.drawImage(img, dx, dy, dw, dh, null);
    }

    private static void drawEmblem(Graphics2D g2, GameId id, float w, float h) {
        float cx = w / 2f;
        float cy = h / 2f;
        float r = Math.min(w, h) * 0.36f;

        Color ivory = new Color(0xF6, 0xEF, 0xE2);
        Color ivoryShadow = new Color(0xCB, 0xBB, 0xA4);
        Color walnut = new Color(0x2D, 0x1E, 0x15);
        Color terracotta = new Color(0xB5, 0x41, 0x30);
        Color brass = new Color(0xC4, 0x92, 0x34);
        Color emerald = new Color(0x1F, 0x6B, 0x4E);
        Color slate = new Color(0x2E, 0x5B, 0x82);

        switch (id) {
            case TIC_TAC_TOE: {
                float g = r * 1.15f;
                float step = (g * 2f) / 3f;
                g2.setColor(new Color(0xF3, 0xE9, 0xD8, 215));
                g2.setStroke(new BasicStroke(3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                for (int i = 1; i <= 2; i++) {
                    float x = cx - g + step * i;
                    g2.drawLine((int) x, (int) (cy - g), (int) x, (int) (cy + g));
                    float y = cy - g + step * i;
                    g2.drawLine((int) (cx - g), (int) y, (int) (cx + g), (int) y);
                }
                float d = step * 0.25f;
                g2.setColor(terracotta);
                g2.setStroke(new BasicStroke(4.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                float x1 = cx - g + step * 0.5f, y1 = cy - g + step * 0.5f;
                g2.drawLine((int) (x1 - d), (int) (y1 - d), (int) (x1 + d), (int) (y1 + d));
                g2.drawLine((int) (x1 + d), (int) (y1 - d), (int) (x1 - d), (int) (y1 + d));
                float x2 = cx + g - step * 0.5f, y2 = cy + g - step * 0.5f;
                g2.drawLine((int) (x2 - d), (int) (y2 - d), (int) (x2 + d), (int) (y2 + d));
                g2.drawLine((int) (x2 + d), (int) (y2 - d), (int) (x2 - d), (int) (y2 + d));
                g2.setColor(ivory);
                g2.draw(new Ellipse2D.Float(cx - d * 1.15f, cy - d * 1.15f, d * 2.3f, d * 2.3f));
                break;
            }
            case CONNECT_FOUR: {
                float bw = r * 2.1f, bh = r * 1.65f;
                g2.setColor(new Color(0x3E, 0x29, 0x1C));
                g2.fill(new RoundRectangle2D.Float(cx - bw / 2, cy - bh / 2, bw, bh, 14, 14));
                float cw = bw / 4f, ch = bh / 3f, dr = Math.min(cw, ch) * 0.34f;
                for (int row = 0; row < 3; row++) {
                    for (int col = 0; col < 4; col++) {
                        float px = cx - bw / 2 + cw * (col + 0.5f);
                        float py = cy - bh / 2 + ch * (row + 0.5f);
                        Color c = ((row == 2 && col <= 2) || (row == 1 && col == 1)) ? terracotta
                            : ((row == 1 && col == 0) || (row == 2 && col == 3) || (row == 0 && col == 1)) ? brass
                            : new Color(0x23, 0x16, 0x0E);
                        g2.setColor(c);
                        g2.fill(new Ellipse2D.Float(px - dr, py - dr, dr * 2, dr * 2));
                    }
                }
                break;
            }
            case CHECKERS: {
                float sz = r * 2f, half = sz / 2f, cs = sz / 4f;
                for (int rr = 0; rr < 4; rr++) {
                    for (int cc = 0; cc < 4; cc++) {
                        g2.setColor((rr + cc) % 2 == 1 ? walnut : ivory);
                        g2.fillRect((int) (cx - half + cc * cs), (int) (cy - half + rr * cs), (int) cs + 1, (int) cs + 1);
                    }
                }
                drawShadedDisc(g2, cx - cs * 0.5f, cy - cs * 0.5f, cs * 0.38f, terracotta, new Color(0x7B, 0x23, 0x18));
                drawShadedDisc(g2, cx + cs * 0.5f, cy + cs * 0.5f, cs * 0.38f, ivory, ivoryShadow);
                break;
            }
            case CHESS: {
                Path2D.Float p = new Path2D.Float();
                p.moveTo(cx - r * 0.7f, cy + r * 0.85f);
                p.lineTo(cx + r * 0.7f, cy + r * 0.85f);
                p.lineTo(cx + r * 0.55f, cy + r * 0.45f);
                p.lineTo(cx + r * 0.85f, cy - r * 0.35f);
                p.lineTo(cx + r * 0.32f, cy + r * 0.05f);
                p.lineTo(cx, cy - r * 0.75f);
                p.lineTo(cx - r * 0.32f, cy + r * 0.05f);
                p.lineTo(cx - r * 0.85f, cy - r * 0.35f);
                p.lineTo(cx - r * 0.55f, cy + r * 0.45f);
                p.closePath();
                g2.setPaint(new GradientPaint(cx, cy - r, ivory, cx, cy + r, ivoryShadow));
                g2.fill(p);
                g2.setColor(brass);
                g2.fill(new Ellipse2D.Float(cx - r * 0.14f, cy - r * 0.99f, r * 0.28f, r * 0.28f));
                break;
            }
            case REVERSI: {
                drawShadedDisc(g2, cx - r * 0.45f, cy - r * 0.35f, r * 0.44f, walnut, Color.BLACK);
                drawShadedDisc(g2, cx + r * 0.45f, cy - r * 0.35f, r * 0.44f, ivory, ivoryShadow);
                drawShadedDisc(g2, cx - r * 0.45f, cy + r * 0.45f, r * 0.44f, ivory, ivoryShadow);
                drawShadedDisc(g2, cx + r * 0.45f, cy + r * 0.45f, r * 0.44f, walnut, Color.BLACK);
                break;
            }
            case BATTLESHIP: {
                g2.setColor(new Color(0x1E, 0x3A, 0x54, 220));
                g2.fill(new Ellipse2D.Float(cx - r, cy - r, r * 2, r * 2));
                g2.setColor(new Color(246, 239, 226, 120));
                g2.setStroke(new BasicStroke(2f));
                g2.draw(new Ellipse2D.Float(cx - r, cy - r, r * 2, r * 2));
                g2.draw(new Ellipse2D.Float(cx - r * 0.6f, cy - r * 0.6f, r * 1.2f, r * 1.2f));
                Path2D.Float ship = new Path2D.Float();
                ship.moveTo(cx - r * 0.65f, cy + r * 0.18f);
                ship.lineTo(cx + r * 0.65f, cy + r * 0.18f);
                ship.lineTo(cx + r * 0.45f, cy + r * 0.45f);
                ship.lineTo(cx - r * 0.45f, cy + r * 0.45f);
                ship.closePath();
                g2.setColor(ivory);
                g2.fill(ship);
                g2.fillRect((int) (cx - r * 0.25f), (int) (cy - r * 0.12f), (int) (r * 0.48f), (int) (r * 0.3f));
                g2.setColor(terracotta);
                g2.fill(new Ellipse2D.Float(cx + r * 0.25f, cy - r * 0.45f, r * 0.26f, r * 0.26f));
                break;
            }
            case DOTS_AND_BOXES: {
                float s = r * 0.72f;
                g2.setColor(new Color(terracotta.getRed(), terracotta.getGreen(), terracotta.getBlue(), 145));
                g2.fillRect((int) (cx - s), (int) (cy - s), (int) s, (int) s);
                g2.setColor(ivory);
                g2.setStroke(new BasicStroke(3.2f));
                g2.drawLine((int) (cx - s), (int) (cy - s), (int) (cx + s), (int) (cy - s));
                g2.drawLine((int) (cx - s), (int) (cy - s), (int) (cx - s), (int) (cy + s));
                g2.drawLine((int) (cx - s), (int) cy, (int) (cx + s), (int) cy);
                g2.drawLine((int) cx, (int) (cy - s), (int) cx, (int) (cy + s));
                for (int dy = -1; dy <= 1; dy++) {
                    for (int dx = -1; dx <= 1; dx++) {
                        g2.fill(new Ellipse2D.Float(cx + dx * s - 4, cy + dy * s - 4, 8, 8));
                    }
                }
                break;
            }
            case MANKALA: {
                float bw = r * 2.25f, bh = r * 1.1f;
                g2.setColor(new Color(0x4C, 0x30, 0x1E));
                g2.fill(new RoundRectangle2D.Float(cx - bw / 2, cy - bh / 2, bw, bh, 22, 22));
                for (int i = -1; i <= 1; i++) {
                    float px = cx + i * (bw * 0.25f);
                    float pr = r * 0.2f;
                    g2.setColor(new Color(0x26, 0x16, 0x0D));
                    g2.fill(new Ellipse2D.Float(px - pr, cy - bh * 0.22f - pr, pr * 2, pr * 2));
                    g2.fill(new Ellipse2D.Float(px - pr, cy + bh * 0.22f - pr, pr * 2, pr * 2));
                    g2.setColor(brass);
                    g2.fill(new Ellipse2D.Float(px - 6, cy - bh * 0.22f - 4, 7, 7));
                    g2.setColor(ivory);
                    g2.fill(new Ellipse2D.Float(px + 1, cy + bh * 0.22f - 4, 7, 7));
                }
                break;
            }
            case GOMOKU: {
                float s = r * 0.55f;
                g2.setColor(new Color(0xE7, 0xD8, 0xC1, 200));
                g2.setStroke(new BasicStroke(2f));
                for (int i = -1; i <= 1; i++) {
                    g2.drawLine((int) (cx - r), (int) (cy + i * s), (int) (cx + r), (int) (cy + i * s));
                    g2.drawLine((int) (cx + i * s), (int) (cy - r), (int) (cx + i * s), (int) (cy + r));
                }
                drawShadedDisc(g2, cx - s, cy - s, r * 0.22f, walnut, Color.BLACK);
                drawShadedDisc(g2, cx, cy, r * 0.22f, walnut, Color.BLACK);
                drawShadedDisc(g2, cx + s, cy + s, r * 0.22f, walnut, Color.BLACK);
                drawShadedDisc(g2, cx + s, cy - s, r * 0.22f, ivory, ivoryShadow);
                drawShadedDisc(g2, cx - s, cy + s, r * 0.22f, ivory, ivoryShadow);
                break;
            }
            case NIM: {
                float sw = r * 0.32f, sh = r * 0.24f;
                for (int row = 0; row <= 2; row++) {
                    int cnt = row + 2;
                    float y = cy - r * 0.55f + row * (sh * 1.55f);
                    float sx = cx - ((cnt - 1) * sw * 1.15f) / 2f;
                    g2.setColor(row == 1 ? brass : ivory);
                    for (int i = 0; i < cnt; i++) {
                        g2.fill(new RoundRectangle2D.Float(sx + i * sw * 1.15f - sw / 2, y, sw, sh, 8, 8));
                    }
                }
                break;
            }
            case HEX: {
                float hr = r * 0.36f;
                float[][] offs = {{0, 0}, {-hr * 1.65f, 0}, {hr * 1.65f, 0}, {-hr * 0.82f, -hr * 1.42f}, {hr * 0.82f, -hr * 1.42f}, {-hr * 0.82f, hr * 1.42f}, {hr * 0.82f, hr * 1.42f}};
                for (int i = 0; i < offs.length; i++) {
                    Color c = (i == 0 || i == 3 || i == 6) ? terracotta : (i == 1 || i == 4) ? slate : ivory;
                    drawHex(g2, cx + offs[i][0], cy + offs[i][1], hr * 0.88f, c);
                }
                break;
            }
            case DOMINO: {
                float dw = r * 0.9f, dh = r * 1.65f;
                g2.setColor(ivory);
                g2.fill(new RoundRectangle2D.Float(cx - dw / 2, cy - dh / 2, dw, dh, 12, 12));
                g2.setColor(walnut);
                g2.setStroke(new BasicStroke(2.5f));
                g2.drawLine((int) (cx - dw * 0.35f), (int) cy, (int) (cx + dw * 0.35f), (int) cy);
                g2.fill(new Ellipse2D.Float(cx - dw * 0.25f, cy - dh * 0.33f, 8, 8));
                g2.fill(new Ellipse2D.Float(cx + dw * 0.12f, cy - dh * 0.2f, 8, 8));
                g2.setColor(terracotta);
                g2.fill(new Ellipse2D.Float(cx - 4, cy + dh * 0.21f, 8, 8));
                g2.fill(new Ellipse2D.Float(cx - dw * 0.25f, cy + dh * 0.1f, 8, 8));
                g2.fill(new Ellipse2D.Float(cx + dw * 0.12f, cy + dh * 0.32f, 8, 8));
                break;
            }
            case MEMORY_DUEL: {
                float cw = r * 0.82f, ch = r * 1.15f;
                g2.setColor(new Color(0x8C, 0x2D, 0x20));
                g2.fill(new RoundRectangle2D.Float(cx - cw * 0.95f, cy - ch * 0.58f, cw, ch, 10, 10));
                g2.setColor(ivory);
                g2.fill(new RoundRectangle2D.Float(cx + cw * 0.05f, cy - ch * 0.42f, cw, ch, 10, 10));
                g2.setColor(brass);
                g2.fill(new Ellipse2D.Float(cx + cw * 0.3f, cy, r * 0.4f, r * 0.4f));
                break;
            }
            case MINESWEEPER_DUEL: {
                float s = r * 0.7f;
                for (int rr = 0; rr < 2; rr++) {
                    for (int cc = 0; cc < 2; cc++) {
                        g2.setColor((rr == 0 && cc == 1) ? new Color(0xDC, 0xD3, 0xC4) : new Color(0x4B, 0x55, 0x5D));
                        g2.fill(new RoundRectangle2D.Float(cx - s + cc * s * 1.05f, cy - s + rr * s * 1.05f, s * 0.95f, s * 0.95f, 8, 8));
                    }
                }
                float fx = cx - s * 0.5f, fy = cy - s * 0.5f;
                g2.setColor(ivory);
                g2.setStroke(new BasicStroke(2.5f));
                g2.drawLine((int) fx, (int) (fy - 10), (int) fx, (int) (fy + 12));
                Path2D.Float fl = new Path2D.Float();
                fl.moveTo(fx, fy - 10);
                fl.lineTo(fx + 14, fy - 3);
                fl.lineTo(fx, fy + 4);
                fl.closePath();
                g2.setColor(terracotta);
                g2.fill(fl);
                break;
            }
            case DICE_DUEL: {
                float ds = r * 1.05f;
                g2.setColor(ivory);
                g2.fill(new RoundRectangle2D.Float(cx - ds * 0.88f, cy - ds * 0.65f, ds, ds, 14, 14));
                g2.setColor(new Color(0xED, 0xE2, 0xCE));
                g2.fill(new RoundRectangle2D.Float(cx - ds * 0.1f, cy - ds * 0.25f, ds, ds, 14, 14));
                g2.setColor(walnut);
                g2.fill(new Ellipse2D.Float(cx - ds * 0.65f, cy - ds * 0.42f, 8, 8));
                g2.fill(new Ellipse2D.Float(cx - ds * 0.30f, cy - ds * 0.02f, 8, 8));
                g2.setColor(terracotta);
                g2.fill(new Ellipse2D.Float(cx + ds * 0.32f, cy + ds * 0.18f, 9, 9));
                break;
            }
            case AIR_HOCKEY: {
                float rw = r * 2.15f, rh = r * 1.35f;
                g2.setColor(new Color(0xF3, 0xEF, 0xE8));
                g2.fill(new RoundRectangle2D.Float(cx - rw / 2, cy - rh / 2, rw, rh, 16, 16));
                g2.setColor(new Color(terracotta.getRed(), terracotta.getGreen(), terracotta.getBlue(), 145));
                g2.setStroke(new BasicStroke(2.5f));
                g2.drawLine((int) cx, (int) (cy - rh / 2), (int) cx, (int) (cy + rh / 2));
                g2.draw(new Ellipse2D.Float(cx - r * 0.3f, cy - r * 0.3f, r * 0.6f, r * 0.6f));
                drawShadedDisc(g2, cx - rw * 0.26f, cy, r * 0.24f, slate, new Color(0x1A, 0x34, 0x4B));
                drawShadedDisc(g2, cx + rw * 0.12f, cy + 4, r * 0.16f, walnut, Color.BLACK);
                break;
            }
            case TABLE_TENNIS: {
                drawShadedDisc(g2, cx - r * 0.2f, cy - r * 0.1f, r * 0.64f, terracotta, new Color(0x7B, 0x23, 0x18));
                g2.setColor(new Color(0xC5, 0x9B, 0x6D));
                g2.fillRect((int) (cx - r * 0.28f), (int) (cy + r * 0.48f), (int) (r * 0.18f), (int) (r * 0.52f));
                drawShadedDisc(g2, cx + r * 0.62f, cy - r * 0.35f, r * 0.22f, ivory, ivoryShadow);
                break;
            }
            case FINGER_SOCCER: {
                g2.setColor(new Color(246, 239, 226, 180));
                g2.setStroke(new BasicStroke(2.5f));
                g2.draw(new Ellipse2D.Float(cx - r * 0.6f, cy - r * 0.6f, r * 1.2f, r * 1.2f));
                g2.drawLine((int) (cx - r * 1.05f), (int) cy, (int) (cx + r * 1.05f), (int) cy);
                drawShadedDisc(g2, cx, cy, r * 0.32f, ivory, ivoryShadow);
                g2.setColor(walnut);
                g2.fill(new Ellipse2D.Float(cx - r * 0.11f, cy - r * 0.11f, r * 0.22f, r * 0.22f));
                break;
            }
            case ARTILLERY_DUEL: {
                Path2D.Float hill = new Path2D.Float();
                hill.moveTo(cx - r * 1.2f, cy + r * 0.85f);
                hill.quadTo(cx - r * 0.2f, cy + r * 0.05f, cx + r * 1.2f, cy + r * 0.85f);
                hill.closePath();
                g2.setColor(emerald);
                g2.fill(hill);
                g2.setColor(walnut);
                g2.setStroke(new BasicStroke(9f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g2.drawLine((int) (cx - r * 0.4f), (int) (cy + r * 0.35f), (int) (cx + r * 0.25f), (int) (cy - r * 0.25f));
                g2.setColor(brass);
                g2.fill(new Ellipse2D.Float(cx - r * 0.6f, cy + r * 0.18f, r * 0.4f, r * 0.4f));
                g2.setColor(terracotta);
                g2.fill(new Ellipse2D.Float(cx + r * 0.4f, cy - r * 0.6f, r * 0.25f, r * 0.25f));
                break;
            }
            case REFLEX_DUEL: {
                g2.setColor(ivory);
                g2.fill(new Ellipse2D.Float(cx - r * 0.9f, cy - r * 0.9f, r * 1.8f, r * 1.8f));
                g2.setColor(terracotta);
                g2.fill(new Ellipse2D.Float(cx - r * 0.62f, cy - r * 0.62f, r * 1.24f, r * 1.24f));
                g2.setColor(ivory);
                g2.fill(new Ellipse2D.Float(cx - r * 0.34f, cy - r * 0.34f, r * 0.68f, r * 0.68f));
                g2.setColor(brass);
                g2.fill(new Ellipse2D.Float(cx - r * 0.14f, cy - r * 0.14f, r * 0.28f, r * 0.28f));
                break;
            }
        }
    }

    public static void drawShadedDisc(Graphics2D g2, float cx, float cy, float r, Color light, Color dark) {
        g2.setColor(new Color(0, 0, 0, 65));
        g2.fill(new Ellipse2D.Float(cx - r + 2f, cy - r + 3f, r * 2f, r * 2f));
        RadialGradientPaint rgp = new RadialGradientPaint(
            cx - r * 0.28f, cy - r * 0.28f, r * 1.3f,
            new float[]{0f, 1f}, new Color[]{light, dark}
        );
        g2.setPaint(rgp);
        g2.fill(new Ellipse2D.Float(cx - r, cy - r, r * 2f, r * 2f));
    }

    private static void drawHex(Graphics2D g2, float cx, float cy, float r, Color fill) {
        Path2D.Float p = new Path2D.Float();
        for (int i = 0; i < 6; i++) {
            double a = (Math.PI / 3.0 * i) - Math.PI / 6.0;
            float px = cx + (float) (r * Math.cos(a));
            float py = cy + (float) (r * Math.sin(a));
            if (i == 0) p.moveTo(px, py); else p.lineTo(px, py);
        }
        p.closePath();
        g2.setColor(fill);
        g2.fill(p);
    }
}

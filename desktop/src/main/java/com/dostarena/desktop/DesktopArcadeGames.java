package com.dostarena.desktop;

import com.dostarena.desktop.DesktopGameBridge.GamePanelContract;
import com.dostarena.desktop.DesktopGameBridge.SessionContext;
import com.dostarena.desktop.DesktopJson.JsonObj;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseMotionAdapter;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.util.Random;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSlider;
import javax.swing.Timer;

public final class DesktopArcadeGames {

    // ==========================================
    // 16. AIR HOCKEY (Havo Xokkeyi)
    // ==========================================
    public static final class AirHockeyPanel extends JPanel implements GamePanelContract {
        private final SessionContext ctx;
        private double puckX = 0.5, puckY = 0.5, puckVx = 0, puckVy = 0;
        private double p0X = 0.5, p0Y = 0.84, p1X = 0.5, p1Y = 0.16;
        private int s0 = 0, s1 = 0;
        private Integer winner = null;
        private int frame = 0;
        private final JLabel bTxt = new JLabel(), bExt = new JLabel();
        private final JPanel banner, canvas;
        private final Timer loop;

        public AirHockeyPanel(SessionContext ctx) {
            super(new BorderLayout(0, 10));
            this.ctx = ctx;
            setOpaque(false);
            banner = DesktopGameBridge.createTurnBanner(bTxt, bExt);
            add(banner, BorderLayout.NORTH);
            resetRound(1.0);

            boolean isClient = !ctx.isBotMode && !ctx.isHost;
            canvas = new JPanel() {
                @Override
                protected void paintComponent(Graphics g) {
                    super.paintComponent(g);
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    float h = getHeight() - 20f, w = Math.min(getWidth() - 20f, h * 0.66f);
                    h = w / 0.66f;
                    float ox = (getWidth() - w) / 2f, oy = (getHeight() - h) / 2f;
                    g2.setColor(new Color(0xF3, 0xEF, 0xE8));
                    g2.fill(new RoundRectangle2D.Float(ox, oy, w, h, 24, 24));
                    g2.setColor(DesktopCatalog.ESPRESSO_WALNUT);
                    g2.setStroke(new BasicStroke(4f));
                    g2.draw(new RoundRectangle2D.Float(ox, oy, w, h, 24, 24));

                    g2.setColor(new Color(0xB3, 0x3F, 0x2E, 145));
                    g2.setStroke(new BasicStroke(3f));
                    g2.drawLine((int) ox, (int) (oy + h / 2), (int) (ox + w), (int) (oy + h / 2));
                    float cr = w * 0.16f;
                    g2.draw(new Ellipse2D.Float(ox + w / 2 - cr, oy + h / 2 - cr, cr * 2, cr * 2));
                    g2.setColor(DesktopCatalog.ESPRESSO_WALNUT);
                    g2.fillRect((int) (ox + w * 0.34f), (int) oy, (int) (w * 0.32f), 10);
                    g2.fillRect((int) (ox + w * 0.34f), (int) (oy + h - 10), (int) (w * 0.32f), 10);

                    double oppX = isClient ? (1 - p0X) : p1X, oppY = isClient ? (1 - p0Y) : p1Y;
                    double myX = isClient ? (1 - p1X) : p0X, myY = isClient ? (1 - p1Y) : p0Y;
                    double px = isClient ? (1 - puckX) : puckX, py = isClient ? (1 - puckY) : puckY;
                    float mr = w * 0.065f, pr = w * 0.038f;
                    g2.setColor(DesktopCatalog.TERRACOTTA_RED);
                    g2.fill(new Ellipse2D.Float((float) (ox + oppX * w - mr), (float) (oy + oppY * h - mr), mr * 2, mr * 2));
                    g2.setColor(DesktopCatalog.COBALT_SLATE);
                    g2.fill(new Ellipse2D.Float((float) (ox + myX * w - mr), (float) (oy + myY * h - mr), mr * 2, mr * 2));
                    g2.setColor(DesktopCatalog.ESPRESSO_WALNUT);
                    g2.fill(new Ellipse2D.Float((float) (ox + px * w - pr), (float) (oy + py * h - pr), pr * 2, pr * 2));
                    g2.dispose();
                }
            };
            canvas.setOpaque(false);
            MouseMotionAdapter drag = new MouseMotionAdapter() {
                @Override
                public void mouseDragged(MouseEvent e) { handleMouse(e.getX(), e.getY()); }
                @Override
                public void mouseMoved(MouseEvent e) { handleMouse(e.getX(), e.getY()); }
                private void handleMouse(int mx, int my) {
                    if (winner != null) return;
                    float h = canvas.getHeight() - 20f, w = Math.min(canvas.getWidth() - 20f, h * 0.66f);
                    h = w / 0.66f;
                    float ox = (canvas.getWidth() - w) / 2f, oy = (canvas.getHeight() - h) / 2f;
                    double nx = Math.max(0.08, Math.min(0.92, (mx - ox) / w));
                    double ny = Math.max(0.55, Math.min(0.93, (my - oy) / h));
                    if (!isClient) { p0X = nx; p0Y = ny; }
                    else {
                        p1X = 1.0 - nx; p1Y = 1.0 - ny;
                        ctx.sendMove(new JsonObj().put("type", "mallet").put("x", p1X).put("y", p1Y));
                    }
                }
            };
            canvas.addMouseMotionListener(drag);
            add(canvas, BorderLayout.CENTER);

            loop = new Timer(16, e -> stepPhysics());
            if (ctx.isBotMode || ctx.isHost) loop.start();
            refresh();
        }

        private void resetRound(double dir) {
            puckX = 0.5; puckY = 0.5;
            puckVx = (new Random().nextDouble() - 0.5) * 0.008;
            puckVy = dir * 0.011;
        }

        private void stepPhysics() {
            if (winner != null) return;
            frame++;
            if (ctx.isBotMode) {
                double tx = puckY < 0.55 ? puckX : 0.5;
                double ty = puckY < 0.42 ? Math.max(0.08, Math.min(0.42, puckY - 0.04)) : 0.16;
                p1X += Math.max(-0.018, Math.min(0.018, tx - p1X));
                p1Y += Math.max(-0.014, Math.min(0.014, ty - p1Y));
            }
            puckX += puckVx; puckY += puckVy;
            puckVx *= 0.994; puckVy *= 0.994;
            double pr = 0.036, mr = 0.062;
            if (puckX < pr) { puckX = pr; puckVx = Math.abs(puckVx); }
            if (puckX > 1 - pr) { puckX = 1 - pr; puckVx = -Math.abs(puckVx); }
            boolean inGoal = puckX >= 0.34 && puckX <= 0.66;
            if (puckY < pr) {
                if (inGoal) { s0++; if (s0 >= 7) { winner = 0; ctx.onRoundFinished(0); } else resetRound(1.0); refresh(); }
                else { puckY = pr; puckVy = Math.abs(puckVy); }
            } else if (puckY > 1 - pr) {
                if (inGoal) { s1++; if (s1 >= 7) { winner = 1; ctx.onRoundFinished(1); } else resetRound(-1.0); refresh(); }
                else { puckY = 1 - pr; puckVy = -Math.abs(puckVy); }
            }
            double[][] ms = {{p0X, p0Y}, {p1X, p1Y}};
            for (double[] m : ms) {
                double dx = puckX - m[0], dy = puckY - m[1], dist = Math.hypot(dx, dy), minD = pr + mr;
                if (dist < minD && dist > 0.0001) {
                    double nx = dx / dist, ny = dy / dist;
                    puckX = m[0] + nx * minD; puckY = m[1] + ny * minD;
                    double sp = Math.max(0.014, Math.min(0.030, Math.hypot(puckVx, puckVy)));
                    puckVx = nx * sp; puckVy = ny * sp;
                }
            }
            if (!ctx.isBotMode && ctx.isHost && frame % 2 == 0) {
                ctx.sendMove(new JsonObj().put("type", "state").put("px", puckX).put("py", puckY)
                    .put("p0x", p0X).put("p0y", p0Y).put("s0", s0).put("s1", s1).put("w", winner == null ? -1 : winner));
            }
            canvas.repaint();
        }

        private void refresh() {
            boolean isClient = !ctx.isBotMode && !ctx.isHost;
            int myS = isClient ? s1 : s0, oppS = isClient ? s0 : s1;
            DesktopGameBridge.updateTurnBanner(banner, bTxt, bExt, ctx.myPlayerIndex, ctx.myPlayerIndex, winner, false, ctx.myName, ctx.opponentName, myS + " : " + oppS + " (7 gacha)");
        }

        @Override
        public void onIncomingEvent(JsonObj p) {
            String t = p.optString("type", "");
            if ("mallet".equals(t)) { p1X = p.getDouble("x"); p1Y = p.getDouble("y"); }
            else if ("state".equals(t) && !ctx.isHost) {
                puckX = p.getDouble("px"); puckY = p.getDouble("py");
                p0X = p.getDouble("p0x"); p0Y = p.getDouble("p0y");
                s0 = p.getInt("s0"); s1 = p.getInt("s1");
                int w = p.optInt("w", -1);
                if (w != -1 && winner == null) { winner = w; ctx.onRoundFinished(w); }
                refresh(); canvas.repaint();
            }
        }

        @Override public void onRematch() { s0 = 0; s1 = 0; winner = null; p0X = 0.5; p0Y = 0.84; p1X = 0.5; p1Y = 0.16; resetRound(1.0); refresh(); canvas.repaint(); }
        @Override public void disposeGame() { loop.stop(); }
    }

    // ==========================================
    // 17. TABLE TENNIS (Stol Tennisi)
    // ==========================================
    public static final class TableTennisPanel extends JPanel implements GamePanelContract {
        private final SessionContext ctx;
        private double ballX = 0.5, ballY = 0.5, ballVx = 0.007, ballVy = 0.011;
        private double p0X = 0.5, p1X = 0.5;
        private int s0 = 0, s1 = 0, frame = 0;
        private Integer winner = null;
        private final JLabel bTxt = new JLabel(), bExt = new JLabel();
        private final JPanel banner, canvas;
        private final Timer loop;

        public TableTennisPanel(SessionContext ctx) {
            super(new BorderLayout(0, 10));
            this.ctx = ctx;
            setOpaque(false);
            banner = DesktopGameBridge.createTurnBanner(bTxt, bExt);
            add(banner, BorderLayout.NORTH);
            boolean isClient = !ctx.isBotMode && !ctx.isHost;

            canvas = new JPanel() {
                @Override
                protected void paintComponent(Graphics g) {
                    super.paintComponent(g);
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    float h = getHeight() - 20f, w = Math.min(getWidth() - 20f, h * 0.68f);
                    h = w / 0.68f;
                    float ox = (getWidth() - w) / 2f, oy = (getHeight() - h) / 2f;
                    g2.setColor(DesktopCatalog.FOREST_EMERALD);
                    g2.fill(new RoundRectangle2D.Float(ox, oy, w, h, 20, 20));
                    g2.setColor(DesktopCatalog.WARM_IVORY);
                    g2.setStroke(new BasicStroke(4f));
                    g2.draw(new RoundRectangle2D.Float(ox, oy, w, h, 20, 20));
                    g2.drawLine((int) ox, (int) (oy + h / 2), (int) (ox + w), (int) (oy + h / 2));
                    g2.setStroke(new BasicStroke(2f));
                    g2.drawLine((int) (ox + w / 2), (int) oy, (int) (ox + w / 2), (int) (oy + h));

                    double topX = isClient ? (1 - p0X) : p1X, botX = isClient ? (1 - p1X) : p0X;
                    double bx = isClient ? (1 - ballX) : ballX, by = isClient ? (1 - ballY) : ballY;
                    float pw = w * 0.24f, ph = 14f;
                    g2.setColor(DesktopCatalog.TERRACOTTA_RED);
                    g2.fill(new RoundRectangle2D.Float((float) (ox + topX * w - pw / 2), oy + h * 0.08f, pw, ph, 10, 10));
                    g2.setColor(DesktopCatalog.BRUSHED_BRASS);
                    g2.fill(new RoundRectangle2D.Float((float) (ox + botX * w - pw / 2), oy + h * 0.89f, pw, ph, 10, 10));
                    float br = w * 0.03f;
                    g2.setColor(DesktopCatalog.WARM_IVORY);
                    g2.fill(new Ellipse2D.Float((float) (ox + bx * w - br), (float) (oy + by * h - br), br * 2, br * 2));
                    g2.dispose();
                }
            };
            canvas.setOpaque(false);
            MouseMotionAdapter move = new MouseMotionAdapter() {
                @Override public void mouseDragged(MouseEvent e) { handle(e.getX()); }
                @Override public void mouseMoved(MouseEvent e) { handle(e.getX()); }
                private void handle(int mx) {
                    if (winner != null) return;
                    float h = canvas.getHeight() - 20f, w = Math.min(canvas.getWidth() - 20f, h * 0.68f);
                    float ox = (canvas.getWidth() - w) / 2f;
                    double nx = Math.max(0.12, Math.min(0.88, (mx - ox) / w));
                    if (!isClient) p0X = nx;
                    else { p1X = 1.0 - nx; ctx.sendMove(new JsonObj().put("type", "pad").put("x", p1X)); }
                }
            };
            canvas.addMouseMotionListener(move);
            add(canvas, BorderLayout.CENTER);
            loop = new Timer(16, e -> step());
            if (ctx.isBotMode || ctx.isHost) loop.start();
            refresh();
        }

        private void resetServe(double dir) { ballX = 0.5; ballY = 0.5; ballVx = (new Random().nextBoolean() ? 1 : -1) * 0.007; ballVy = dir * 0.011; }

        private void step() {
            if (winner != null) return;
            frame++;
            if (ctx.isBotMode) p1X = Math.max(0.12, Math.min(0.88, p1X + Math.max(-0.016, Math.min(0.016, ballX - p1X))));
            ballX += ballVx; ballY += ballVy;
            if (ballX < 0.03) { ballX = 0.03; ballVx = Math.abs(ballVx); }
            if (ballX > 0.97) { ballX = 0.97; ballVx = -Math.abs(ballVx); }
            double padHalf = 0.12;
            if (ballY >= 0.88 && ballY <= 0.93 && ballVy > 0 && Math.abs(ballX - p0X) <= padHalf) {
                ballVy = -Math.min(0.022, Math.abs(ballVy) * 1.03);
                ballVx = ((ballX - p0X) / padHalf) * 0.015;
            }
            if (ballY <= 0.12 && ballY >= 0.07 && ballVy < 0 && Math.abs(ballX - p1X) <= padHalf) {
                ballVy = Math.min(0.022, Math.abs(ballVy) * 1.03);
                ballVx = ((ballX - p1X) / padHalf) * 0.015;
            }
            if (ballY < 0.02) { s0++; if (s0 >= 7) { winner = 0; ctx.onRoundFinished(0); } else resetServe(1.0); refresh(); }
            else if (ballY > 0.98) { s1++; if (s1 >= 7) { winner = 1; ctx.onRoundFinished(1); } else resetServe(-1.0); refresh(); }
            if (!ctx.isBotMode && ctx.isHost && frame % 2 == 0) {
                ctx.sendMove(new JsonObj().put("type", "state").put("bx", ballX).put("by", ballY)
                    .put("p0x", p0X).put("s0", s0).put("s1", s1).put("w", winner == null ? -1 : winner));
            }
            canvas.repaint();
        }

        private void refresh() {
            boolean isClient = !ctx.isBotMode && !ctx.isHost;
            int ms = isClient ? s1 : s0, os = isClient ? s0 : s1;
            DesktopGameBridge.updateTurnBanner(banner, bTxt, bExt, ctx.myPlayerIndex, ctx.myPlayerIndex, winner, false, ctx.myName, ctx.opponentName, ms + " : " + os + " (7 gacha)");
        }

        @Override
        public void onIncomingEvent(JsonObj p) {
            String t = p.optString("type", "");
            if ("pad".equals(t)) p1X = p.getDouble("x");
            else if ("state".equals(t) && !ctx.isHost) {
                ballX = p.getDouble("bx"); ballY = p.getDouble("by"); p0X = p.getDouble("p0x");
                s0 = p.getInt("s0"); s1 = p.getInt("s1");
                int w = p.optInt("w", -1);
                if (w != -1 && winner == null) { winner = w; ctx.onRoundFinished(w); }
                refresh(); canvas.repaint();
            }
        }
        @Override public void onRematch() { s0 = 0; s1 = 0; winner = null; p0X = 0.5; p1X = 0.5; resetServe(1.0); refresh(); canvas.repaint(); }
        @Override public void disposeGame() { loop.stop(); }
    }

    // ==========================================
    // 18. FINGER SOCCER (Stol Futbol 3v3)
    // ==========================================
    public static final class FingerSoccerPanel extends JPanel implements GamePanelContract {
        private static final class Body {
            double x, y, vx, vy; int owner;
            Body(double x, double y, int o) { this.x = x; this.y = y; this.owner = o; }
        }
        private final SessionContext ctx;
        private Body[] bodies;
        private int turn = 0, s0 = 0, s1 = 0, simStep = 0;
        private boolean simulating = false;
        private Integer winner = null, dragIdx = null;
        private int dragX, dragY;
        private final JLabel bTxt = new JLabel(), bExt = new JLabel();
        private final JPanel banner, canvas;
        private Timer simTimer, botTimer;

        public FingerSoccerPanel(SessionContext ctx) {
            super(new BorderLayout(0, 10));
            this.ctx = ctx;
            this.bodies = initBodies();
            setOpaque(false);
            banner = DesktopGameBridge.createTurnBanner(bTxt, bExt);
            add(banner, BorderLayout.NORTH);

            canvas = new JPanel() {
                @Override
                protected void paintComponent(Graphics g) {
                    super.paintComponent(g);
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    float h = getHeight() - 20f, w = Math.min(getWidth() - 20f, h * 0.68f);
                    h = w / 0.68f;
                    float ox = (getWidth() - w) / 2f, oy = (getHeight() - h) / 2f;
                    g2.setClip(new RoundRectangle2D.Float(ox, oy, w, h, 20, 20));
                    if (DesktopCatalog.BG_TURF != null) g2.drawImage(DesktopCatalog.BG_TURF, (int) ox, (int) oy, (int) w, (int) h, null);
                    else { g2.setColor(DesktopCatalog.FOREST_EMERALD); g2.fillRect((int) ox, (int) oy, (int) w, (int) h); }
                    g2.setClip(null);
                    g2.setColor(new Color(250, 246, 240, 170));
                    g2.setStroke(new BasicStroke(2.5f));
                    g2.drawLine((int) ox, (int) (oy + h / 2), (int) (ox + w), (int) (oy + h / 2));
                    float cr = w * 0.16f;
                    g2.draw(new Ellipse2D.Float(ox + w / 2 - cr, oy + h / 2 - cr, cr * 2, cr * 2));
                    g2.fillRect((int) (ox + w * 0.32f), (int) oy, (int) (w * 0.36f), 10);
                    g2.fillRect((int) (ox + w * 0.32f), (int) (oy + h - 10), (int) (w * 0.36f), 10);

                    for (int i = 0; i < bodies.length; i++) {
                        Body b = bodies[i];
                        float r = (i == 6) ? w * 0.036f : w * 0.055f;
                        float cx = (float) (ox + b.x * w), cy = (float) (oy + b.y * h);
                        Color col = b.owner == 0 ? DesktopCatalog.COBALT_SLATE : b.owner == 1 ? DesktopCatalog.TERRACOTTA_RED : DesktopCatalog.WARM_IVORY;
                        g2.setColor(col);
                        g2.fill(new Ellipse2D.Float(cx - r, cy - r, r * 2, r * 2));
                        if (b.owner != -1) {
                            g2.setColor(DesktopCatalog.WARM_IVORY);
                            g2.setStroke(new BasicStroke(2f));
                            g2.draw(new Ellipse2D.Float(cx - r, cy - r, r * 2, r * 2));
                        }
                    }
                    if (dragIdx != null) {
                        Body b = bodies[dragIdx];
                        g2.setColor(DesktopCatalog.BRUSHED_BRASS);
                        g2.setStroke(new BasicStroke(5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                        g2.drawLine((int) (ox + b.x * w), (int) (oy + b.y * h), dragX, dragY);
                    }
                    g2.setColor(DesktopCatalog.ESPRESSO_WALNUT);
                    g2.setStroke(new BasicStroke(3f));
                    g2.draw(new RoundRectangle2D.Float(ox, oy, w, h, 20, 20));
                    g2.dispose();
                }
            };
            canvas.setOpaque(false);
            MouseAdapter ma = new MouseAdapter() {
                @Override
                public void mousePressed(MouseEvent e) {
                    if (turn != ctx.myPlayerIndex || simulating || winner != null) return;
                    float h = canvas.getHeight() - 20f, w = Math.min(canvas.getWidth() - 20f, h * 0.68f);
                    h = w / 0.68f;
                    float ox = (canvas.getWidth() - w) / 2f, oy = (canvas.getHeight() - h) / 2f;
                    double nx = (e.getX() - ox) / w, ny = (e.getY() - oy) / h;
                    int minI = ctx.myPlayerIndex == 0 ? 0 : 3, maxI = ctx.myPlayerIndex == 0 ? 2 : 5;
                    for (int i = minI; i <= maxI; i++) {
                        if (Math.hypot(bodies[i].x - nx, bodies[i].y - ny) < 0.09) {
                            dragIdx = i; dragX = e.getX(); dragY = e.getY(); break;
                        }
                    }
                }
                @Override public void mouseDragged(MouseEvent e) { if (dragIdx != null) { dragX = e.getX(); dragY = e.getY(); canvas.repaint(); } }
                @Override public void mouseReleased(MouseEvent e) {
                    if (dragIdx == null) return;
                    int idx = dragIdx; dragIdx = null;
                    float h = canvas.getHeight() - 20f, w = Math.min(canvas.getWidth() - 20f, h * 0.68f);
                    h = w / 0.68f;
                    float ox = (canvas.getWidth() - w) / 2f, oy = (canvas.getHeight() - h) / 2f;
                    double sx = ox + bodies[idx].x * w, sy = oy + bodies[idx].y * h;
                    double vx = Math.max(-0.055, Math.min(0.055, (sx - e.getX()) / w * 0.14));
                    double vy = Math.max(-0.055, Math.min(0.055, (sy - e.getY()) / h * 0.14));
                    if (Math.hypot(vx, vy) > 0.005) {
                        startShot(idx, vx, vy, ctx.myPlayerIndex);
                        ctx.sendMove(new JsonObj().put("d", idx).put("vx", vx).put("vy", vy).put("player", ctx.myPlayerIndex));
                    } else canvas.repaint();
                }
            };
            canvas.addMouseListener(ma);
            canvas.addMouseMotionListener(ma);
            add(canvas, BorderLayout.CENTER);
            refresh();
        }

        private static Body[] initBodies() {
            return new Body[]{
                new Body(0.5, 0.82, 0), new Body(0.3, 0.68, 0), new Body(0.7, 0.68, 0),
                new Body(0.5, 0.18, 1), new Body(0.3, 0.32, 1), new Body(0.7, 0.32, 1),
                new Body(0.5, 0.5, -1)
            };
        }

        private void startShot(int diskIdx, double vx, double vy, int player) {
            simulating = true; simStep = 0;
            bodies[diskIdx].vx = vx; bodies[diskIdx].vy = vy;
            if (simTimer != null) simTimer.stop();
            simTimer = new Timer(16, e -> {
                simStep++;
                boolean moving = false;
                Integer goalBy = null;
                for (int i = 0; i < bodies.length; i++) {
                    Body b = bodies[i];
                    b.x += b.vx; b.y += b.vy; b.vx *= 0.96; b.vy *= 0.96;
                    if (Math.abs(b.vx) > 0.0005 || Math.abs(b.vy) > 0.0005) moving = true;
                    double r = (i == 6) ? 0.036 : 0.055;
                    if (b.x < r) { b.x = r; b.vx = Math.abs(b.vx) * 0.85; }
                    if (b.x > 1 - r) { b.x = 1 - r; b.vx = -Math.abs(b.vx) * 0.85; }
                    if (i == 6 && b.x >= 0.32 && b.x <= 0.68) {
                        if (b.y < 0.02) { goalBy = 0; break; }
                        if (b.y > 0.98) { goalBy = 1; break; }
                    }
                    if (b.y < r) { b.y = r; b.vy = Math.abs(b.vy) * 0.85; }
                    if (b.y > 1 - r) { b.y = 1 - r; b.vy = -Math.abs(b.vy) * 0.85; }
                }
                if (goalBy != null) {
                    simTimer.stop(); simulating = false;
                    if (goalBy == 0) { s0++; if (s0 >= 3) { winner = 0; ctx.onRoundFinished(0); } else bodies = initBodies(); }
                    else { s1++; if (s1 >= 3) { winner = 1; ctx.onRoundFinished(1); } else bodies = initBodies(); }
                    if (winner == null) { turn = 1 - player; maybeBot(); }
                    refresh(); canvas.repaint(); return;
                }
                for (int i = 0; i < bodies.length; i++) for (int j = i + 1; j < bodies.length; j++) {
                    Body a = bodies[i], b = bodies[j];
                    double ra = (i == 6) ? 0.036 : 0.055, rb = (j == 6) ? 0.036 : 0.055;
                    double dx = b.x - a.x, dy = b.y - a.y, d = Math.hypot(dx, dy), minD = ra + rb;
                    if (d < minD && d > 0.0001) {
                        double nx = dx / d, ny = dy / d, ov = (minD - d) * 0.5;
                        a.x -= nx * ov; a.y -= ny * ov; b.x += nx * ov; b.y += ny * ov;
                        double dot = (a.vx - b.vx) * nx + (a.vy - b.vy) * ny;
                        if (dot > 0) { a.vx -= dot * nx * 0.9; a.vy -= dot * ny * 0.9; b.vx += dot * nx * 0.9; b.vy += dot * ny * 0.9; }
                    }
                }
                canvas.repaint();
                if (!moving || simStep >= 140) {
                    simTimer.stop(); simulating = false;
                    turn = 1 - player;
                    refresh(); maybeBot();
                }
            });
            simTimer.start();
        }

        private void maybeBot() {
            if (!ctx.isBotMode || turn != 1 || simulating || winner != null) return;
            botTimer = new Timer(520, e -> {
                Body ball = bodies[6];
                int best = 3; double bestD = Double.MAX_VALUE;
                for (int i = 3; i <= 5; i++) {
                    double d = Math.hypot(bodies[i].x - ball.x, bodies[i].y - ball.y);
                    if (d < bestD) { bestD = d; best = i; }
                }
                double dx = ball.x - bodies[best].x, dy = ball.y - bodies[best].y, len = Math.max(0.01, Math.hypot(dx, dy));
                startShot(best, (dx / len) * 0.042, (dy / len) * 0.042, 1);
            });
            botTimer.setRepeats(false); botTimer.start();
        }

        private void refresh() { DesktopGameBridge.updateTurnBanner(banner, bTxt, bExt, turn, ctx.myPlayerIndex, winner, false, ctx.myName, ctx.opponentName, s0 + " : " + s1 + " (3 gol)"); }
        @Override public void onIncomingEvent(JsonObj p) { startShot(p.getInt("d"), p.getDouble("vx"), p.getDouble("vy"), p.getInt("player")); }
        @Override public void onRematch() { if (simTimer != null) simTimer.stop(); simulating = false; s0 = 0; s1 = 0; turn = 0; winner = null; bodies = initBodies(); refresh(); canvas.repaint(); }
        @Override public void disposeGame() { if (simTimer != null) simTimer.stop(); if (botTimer != null) botTimer.stop(); }
    }

    // ==========================================
    // 19. ARTILLERY DUEL (Toʻpchi Dueli)
    // ==========================================
    public static final class ArtilleryDuelPanel extends JPanel implements GamePanelContract {
        private final SessionContext ctx;
        private int hp0 = 100, hp1 = 100, turn = 0;
        private double wind = new Random().nextInt(13) - 6;
        private Double shellX = null, shellY = null;
        private boolean firing = false;
        private Integer winner = null;
        private final JLabel bTxt = new JLabel(), bExt = new JLabel(), angleLbl = new JLabel(), powerLbl = new JLabel();
        private final JSlider angleSlider = new JSlider(15, 80, 45), powerSlider = new JSlider(30, 100, 65);
        private final JButton fireBtn;
        private final JPanel banner, canvas;
        private Timer fireTimer, botTimer;

        public ArtilleryDuelPanel(SessionContext ctx) {
            super(new BorderLayout(0, 10));
            this.ctx = ctx;
            setOpaque(false);
            banner = DesktopGameBridge.createTurnBanner(bTxt, bExt);
            add(banner, BorderLayout.NORTH);

            canvas = new JPanel() {
                @Override
                protected void paintComponent(Graphics g) {
                    super.paintComponent(g);
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    int w = getWidth() - 16, h = getHeight() - 16, ox = 8, oy = 8;
                    g2.setPaint(new GradientPaint(0, oy, new Color(0xDC, 0xE7, 0xEE), 0, oy + h, new Color(0xF6, 0xEF, 0xE2)));
                    g2.fill(new RoundRectangle2D.Float(ox, oy, w, h, 18, 18));

                    Path2D.Float ground = new Path2D.Float();
                    ground.moveTo(ox, oy + h * 0.78f);
                    ground.lineTo(ox + w * 0.34f, oy + h * 0.78f);
                    ground.lineTo(ox + w * 0.50f, oy + h * 0.50f);
                    ground.lineTo(ox + w * 0.66f, oy + h * 0.78f);
                    ground.lineTo(ox + w, oy + h * 0.78f);
                    ground.lineTo(ox + w, oy + h);
                    ground.lineTo(ox, oy + h);
                    ground.closePath();
                    g2.setColor(DesktopCatalog.FOREST_EMERALD);
                    g2.fill(ground);

                    g2.setColor(DesktopCatalog.COBALT_SLATE);
                    g2.fill(new RoundRectangle2D.Float(ox + w * 0.08f, oy + h * 0.71f, w * 0.08f, h * 0.07f, 8, 8));
                    g2.setColor(DesktopCatalog.TERRACOTTA_RED);
                    g2.fill(new RoundRectangle2D.Float(ox + w * 0.84f, oy + h * 0.71f, w * 0.08f, h * 0.07f, 8, 8));
                    if (shellX != null && shellY != null) {
                        g2.setColor(DesktopCatalog.ESPRESSO_WALNUT);
                        g2.fill(new Ellipse2D.Float((float) (ox + shellX * w - 6), (float) (oy + shellY * h - 6), 12, 12));
                    }
                    g2.setColor(DesktopCatalog.ESPRESSO_WALNUT);
                    g2.setStroke(new BasicStroke(2f));
                    g2.draw(new RoundRectangle2D.Float(ox, oy, w, h, 18, 18));
                    g2.dispose();
                }
            };
            canvas.setOpaque(false);
            add(canvas, BorderLayout.CENTER);

            JPanel controls = new JPanel(new BorderLayout(0, 8));
            controls.setOpaque(false);
            JPanel sliders = new JPanel(new GridLayout(2, 2, 10, 4));
            sliders.setOpaque(false);
            angleSlider.setOpaque(false); powerSlider.setOpaque(false);
            angleLbl.setFont(DesktopCatalog.jakarta(13f, true));
            powerLbl.setFont(DesktopCatalog.jakarta(13f, true));
            angleSlider.addChangeListener(e -> angleLbl.setText("Burchak: " + angleSlider.getValue() + "\u00B0"));
            powerSlider.addChangeListener(e -> powerLbl.setText("Kuch: " + powerSlider.getValue() + "%"));
            angleLbl.setText("Burchak: 45\u00B0"); powerLbl.setText("Kuch: 65%");
            sliders.add(angleLbl); sliders.add(angleSlider);
            sliders.add(powerLbl); sliders.add(powerSlider);

            fireBtn = DesktopGameBridge.createStyledButton("Otish!", DesktopCatalog.FOREST_EMERALD, Color.WHITE);
            fireBtn.addActionListener(e -> {
                double a = angleSlider.getValue(), p = powerSlider.getValue(), nw = new Random().nextInt(13) - 6;
                launchShell(a, p, ctx.myPlayerIndex, nw);
                ctx.sendMove(new JsonObj().put("a", a).put("p", p).put("nw", nw).put("player", ctx.myPlayerIndex));
            });
            controls.add(sliders, BorderLayout.CENTER);
            controls.add(fireBtn, BorderLayout.SOUTH);
            add(controls, BorderLayout.SOUTH);
            refresh();
        }

        private void launchShell(double ang, double pow, int player, double nextWind) {
            firing = true; refresh();
            double dir = player == 0 ? 1.0 : -1.0, rad = Math.toRadians(ang);
            final double[] st = {player == 0 ? 0.12 : 0.88, 0.78, dir * Math.cos(rad) * (pow / 100.0) * 0.025, -Math.sin(rad) * (pow / 100.0) * 0.025};
            double tx = player == 0 ? 0.88 : 0.12, ty = 0.78;
            if (fireTimer != null) fireTimer.stop();
            fireTimer = new Timer(16, e -> {
                st[2] += wind * 0.000018;
                st[3] += 0.00042;
                st[0] += st[2]; st[1] += st[3];
                shellX = st[0]; shellY = st[1];
                double hillH = (st[0] >= 0.34 && st[0] <= 0.66) ? 0.78 - (1.0 - Math.abs(st[0] - 0.5) / 0.16) * 0.28 : 0.78;
                boolean done = false;
                if (Math.hypot(st[0] - tx, st[1] - ty) < 0.08) {
                    if (player == 0) hp1 = Math.max(0, hp1 - 34); else hp0 = Math.max(0, hp0 - 34);
                    done = true;
                } else if (st[1] >= hillH || st[0] < 0 || st[0] > 1) {
                    if (Math.hypot(st[0] - tx, st[1] - ty) < 0.13) {
                        if (player == 0) hp1 = Math.max(0, hp1 - 20); else hp0 = Math.max(0, hp0 - 20);
                    }
                    done = true;
                }
                canvas.repaint();
                if (done) {
                    fireTimer.stop();
                    shellX = null; shellY = null; wind = nextWind; firing = false;
                    if (hp0 <= 0) { winner = 1; ctx.onRoundFinished(1); }
                    else if (hp1 <= 0) { winner = 0; ctx.onRoundFinished(0); }
                    else {
                        turn = 1 - player;
                        if (ctx.isBotMode && turn == 1) {
                            botTimer = new Timer(500, ev -> {
                                Random rnd = new Random();
                                launchShell(38 + rnd.nextInt(24), 58 + rnd.nextInt(20), 1, rnd.nextInt(13) - 6);
                            });
                            botTimer.setRepeats(false); botTimer.start();
                        }
                    }
                    refresh(); canvas.repaint();
                }
            });
            fireTimer.start();
        }

        private void refresh() {
            fireBtn.setEnabled(turn == ctx.myPlayerIndex && !firing && winner == null);
            String wStr = wind >= 0 ? "+" + (int) wind : String.valueOf((int) wind);
            DesktopGameBridge.updateTurnBanner(banner, bTxt, bExt, turn, ctx.myPlayerIndex, winner, false, ctx.myName, ctx.opponentName, "HP: " + hp0 + " vs " + hp1 + " | Shamol: " + wStr);
        }

        @Override public void onIncomingEvent(JsonObj p) { launchShell(p.getDouble("a"), p.getDouble("p"), p.getInt("player"), p.getDouble("nw")); }
        @Override public void onRematch() { if (fireTimer != null) fireTimer.stop(); hp0 = 100; hp1 = 100; turn = 0; winner = null; firing = false; shellX = null; shellY = null; wind = new Random().nextInt(13) - 6; refresh(); canvas.repaint(); }
        @Override public void disposeGame() { if (fireTimer != null) fireTimer.stop(); if (botTimer != null) botTimer.stop(); }
    }

    // ==========================================
    // 20. REFLEX DUEL (Tezkor Reaksiya - 5 raund)
    // ==========================================
    public static final class ReflexDuelPanel extends JPanel implements GamePanelContract {
        private final SessionContext ctx;
        private int round = 1, s0 = 0, s1 = 0;
        private String phase = "WAIT";
        private long goMs = 0L;
        private Long myTimeMs = null, oppTimeMs = null;
        private Integer winner = null;
        private final JLabel bTxt = new JLabel(), bExt = new JLabel();
        private final JPanel banner;
        private final JButton targetBtn, nextBtn;
        private Timer armTimer, botTimer;

        public ReflexDuelPanel(SessionContext ctx) {
            super(new BorderLayout(0, 10));
            this.ctx = ctx;
            setOpaque(false);
            banner = DesktopGameBridge.createTurnBanner(bTxt, bExt);
            add(banner, BorderLayout.NORTH);

            JPanel center = new JPanel(new BorderLayout(0, 12));
            center.setBackground(DesktopCatalog.TOASTED_PARCHMENT);
            center.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(DesktopCatalog.SOFT_STONE, 2),
                BorderFactory.createEmptyBorder(30, 30, 30, 30)
            ));

            targetBtn = new JButton("KUTING...") {
                @Override
                protected void paintComponent(Graphics g) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    int s = Math.min(getWidth(), getHeight()) - 10;
                    int ox = (getWidth() - s) / 2, oy = (getHeight() - s) / 2;
                    g2.setColor(getBackground());
                    g2.fill(new Ellipse2D.Float(ox, oy, s, s));
                    g2.dispose();
                    super.paintComponent(g);
                }
            };
            targetBtn.setContentAreaFilled(false);
            targetBtn.setBorderPainted(false);
            targetBtn.setFocusPainted(false);
            targetBtn.setOpaque(false);
            targetBtn.setForeground(DesktopCatalog.WARM_IVORY);
            targetBtn.setFont(DesktopCatalog.mono(20f, true));
            targetBtn.setPreferredSize(new Dimension(220, 220));
            targetBtn.addActionListener(e -> {
                if ("GO".equals(phase) && myTimeMs == null && winner == null) {
                    long react = Math.max(50L, System.currentTimeMillis() - goMs);
                    myTimeMs = react;
                    ctx.sendMove(new JsonObj().put("action", "tap").put("ms", react));
                    evaluateIfReady();
                    refresh();
                }
            });

            nextBtn = DesktopGameBridge.createStyledButton("Keyingi raund", DesktopCatalog.FOREST_EMERALD, Color.WHITE);
            nextBtn.setVisible(false);
            nextBtn.addActionListener(e -> {
                round++;
                long d = 1200L + new Random().nextInt(1800);
                scheduleArm(d);
                ctx.sendMove(new JsonObj().put("action", "arm").put("delay", d).put("round", round));
            });

            JPanel wrapBtn = new JPanel();
            wrapBtn.setOpaque(false);
            wrapBtn.add(targetBtn);
            JPanel wrapNext = new JPanel();
            wrapNext.setOpaque(false);
            wrapNext.add(nextBtn);

            center.add(wrapBtn, BorderLayout.CENTER);
            center.add(wrapNext, BorderLayout.SOUTH);
            add(center, BorderLayout.CENTER);

            if (ctx.isBotMode || ctx.isHost) {
                long d = 1200L + new Random().nextInt(2000);
                scheduleArm(d);
                ctx.sendMove(new JsonObj().put("action", "arm").put("delay", d).put("round", round));
            }
            refresh();
        }

        private void scheduleArm(long delayMs) {
            phase = "WAIT"; myTimeMs = null; oppTimeMs = null; nextBtn.setVisible(false);
            if (armTimer != null) armTimer.stop();
            armTimer = new Timer((int) delayMs, e -> {
                goMs = System.currentTimeMillis();
                phase = "GO";
                refresh();
                if (ctx.isBotMode) {
                    long br = 280L + new Random().nextInt(200);
                    botTimer = new Timer((int) br, ev -> {
                        if (oppTimeMs == null && "GO".equals(phase)) {
                            oppTimeMs = br;
                            evaluateIfReady();
                            refresh();
                        }
                    });
                    botTimer.setRepeats(false); botTimer.start();
                }
            });
            armTimer.setRepeats(false); armTimer.start();
            refresh();
        }

        private void evaluateIfReady() {
            if (myTimeMs != null && oppTimeMs != null && "GO".equals(phase)) {
                phase = "ROUND_END";
                if (myTimeMs < oppTimeMs) { if (ctx.myPlayerIndex == 0) s0++; else s1++; }
                else if (oppTimeMs < myTimeMs) { if (ctx.myPlayerIndex == 0) s1++; else s0++; }
                if (round >= 5) {
                    winner = s0 > s1 ? 0 : (s1 > s0 ? 1 : null);
                    ctx.onRoundFinished(winner);
                } else if (ctx.isBotMode || ctx.isHost) {
                    nextBtn.setText("Keyingi raund (" + round + " -> " + (round + 1) + ")");
                    nextBtn.setVisible(true);
                }
            }
        }

        private void refresh() {
            targetBtn.setBackground("GO".equals(phase) ? DesktopCatalog.FOREST_EMERALD : "ROUND_END".equals(phase) ? DesktopCatalog.BRUSHED_BRASS : DesktopCatalog.TERRACOTTA_RED);
            if ("WAIT".equals(phase)) targetBtn.setText("KUTING...");
            else if ("GO".equals(phase) && myTimeMs == null) targetBtn.setText("BOSING!");
            else if ("GO".equals(phase)) targetBtn.setText(myTimeMs + " ms");
            else targetBtn.setText("<html><center>Siz: " + (myTimeMs != null ? myTimeMs : "-") + " ms<br>Raqib: " + (oppTimeMs != null ? oppTimeMs : "-") + " ms</center></html>");

            int ms = ctx.myPlayerIndex == 0 ? s0 : s1, os = ctx.myPlayerIndex == 0 ? s1 : s0;
            boolean draw = winner == null && round >= 5 && "ROUND_END".equals(phase) && s0 == s1;
            DesktopGameBridge.updateTurnBanner(banner, bTxt, bExt, ctx.myPlayerIndex, ctx.myPlayerIndex, winner, draw, ctx.myName, ctx.opponentName, "Raund " + round + "/5 • " + ms + " : " + os);
        }

        @Override
        public void onIncomingEvent(JsonObj p) {
            String act = p.optString("action", "");
            if ("arm".equals(act)) { round = p.getInt("round"); scheduleArm(p.getLong("delay")); }
            else if ("tap".equals(act)) { oppTimeMs = p.getLong("ms"); evaluateIfReady(); refresh(); }
        }

        @Override
        public void onRematch() {
            round = 1; s0 = 0; s1 = 0; winner = null;
            if (ctx.isBotMode || ctx.isHost) {
                long d = 1200L + new Random().nextInt(2000);
                scheduleArm(d);
                ctx.sendMove(new JsonObj().put("action", "arm").put("delay", d).put("round", 1));
            }
        }
        @Override public void disposeGame() { if (armTimer != null) armTimer.stop(); if (botTimer != null) botTimer.stop(); }
    }
}

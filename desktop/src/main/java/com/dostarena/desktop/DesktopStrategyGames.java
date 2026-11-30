package com.dostarena.desktop;

import com.dostarena.desktop.DesktopGameBridge.GamePanelContract;
import com.dostarena.desktop.DesktopGameBridge.SessionContext;
import com.dostarena.desktop.DesktopJson.JsonArr;
import com.dostarena.desktop.DesktopJson.JsonObj;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.Timer;

public final class DesktopStrategyGames {

    private static Timer runLater(int ms, Runnable r) {
        Timer t = new Timer(ms, e -> r.run());
        t.setRepeats(false);
        t.start();
        return t;
    }

    // ==========================================
    // 6. BATTLESHIP (Dengiz Jangi 8x8)
    // ==========================================
    public static final class BattleshipPanel extends JPanel implements GamePanelContract {
        private final SessionContext ctx;
        private final int n = 8;
        private final int[] shipSizes = {4, 3, 3, 2, 2};
        private int[] myFleet, oppFleet, myShots = new int[64], oppShots = new int[64];
        private boolean myReady = false, oppReady;
        private int turn = 0;
        private Integer winner = null;
        private final JLabel bTxt = new JLabel(), bExt = new JLabel();
        private JPanel banner, readyControls, radarCanvas, fleetCanvas;
        private Timer botTimer;

        public BattleshipPanel(SessionContext ctx) {
            super(new BorderLayout(0, 10));
            this.ctx = ctx;
            this.oppReady = ctx.isBotMode;
            this.myFleet = randomFleet();
            this.oppFleet = ctx.isBotMode ? randomFleet() : new int[64];
            setOpaque(false);

            banner = DesktopGameBridge.createTurnBanner(bTxt, bExt);
            readyControls = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 4));
            readyControls.setOpaque(false);
            JButton shuffleBtn = DesktopGameBridge.createStyledButton("Qayta joylash", DesktopCatalog.WARM_LINEN, DesktopCatalog.TEXT_PRIMARY);
            JButton readyBtn = DesktopGameBridge.createStyledButton("Tayyor!", DesktopCatalog.FOREST_EMERALD, Color.WHITE);
            shuffleBtn.addActionListener(e -> { myFleet = randomFleet(); fleetCanvas.repaint(); });
            readyBtn.addActionListener(e -> {
                myReady = true;
                readyControls.setVisible(false);
                JsonArr arr = new JsonArr();
                for (int v : myFleet) arr.put(v);
                ctx.sendMove(new JsonObj().put("action", "ready").put("fleet", arr));
                refresh();
            });
            readyControls.add(shuffleBtn);
            readyControls.add(readyBtn);

            JPanel top = new JPanel(new BorderLayout(0, 6));
            top.setOpaque(false);
            top.add(banner, BorderLayout.NORTH);
            top.add(readyControls, BorderLayout.SOUTH);
            add(top, BorderLayout.NORTH);

            radarCanvas = new JPanel() {
                @Override
                protected void paintComponent(Graphics g) {
                    super.paintComponent(g);
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    int s = Math.min(getWidth(), getHeight()) - 20;
                    int ox = (getWidth() - s) / 2, oy = (getHeight() - s) / 2;
                    g2.setColor(new Color(0x1F, 0x38, 0x4D));
                    g2.fill(new RoundRectangle2D.Float(ox, oy, s, s, 18, 18));
                    float cell = s / (float) n;
                    g2.setColor(new Color(250, 246, 240, 55));
                    for (int i = 1; i < n; i++) {
                        g2.drawLine((int) (ox + cell * i), oy, (int) (ox + cell * i), oy + s);
                        g2.drawLine(ox, (int) (oy + cell * i), ox + s, (int) (oy + cell * i));
                    }
                    for (int idx = 0; idx < 64; idx++) {
                        int r = idx / n, c = idx % n;
                        float cx = ox + c * cell + cell / 2f, cy = oy + r * cell + cell / 2f;
                        if (myShots[idx] == 1) {
                            g2.setColor(new Color(250, 246, 240, 150));
                            float dr = cell * 0.14f;
                            g2.fill(new Ellipse2D.Float(cx - dr, cy - dr, dr * 2, dr * 2));
                        } else if (myShots[idx] == 2) {
                            g2.setColor(DesktopCatalog.TERRACOTTA_RED);
                            float dr = cell * 0.32f;
                            g2.fill(new Ellipse2D.Float(cx - dr, cy - dr, dr * 2, dr * 2));
                            g2.setColor(DesktopCatalog.WARM_IVORY);
                            g2.setStroke(new BasicStroke(2.5f));
                            g2.drawLine((int) (cx - cell * 0.15f), (int) (cy - cell * 0.15f), (int) (cx + cell * 0.15f), (int) (cy + cell * 0.15f));
                            g2.drawLine((int) (cx + cell * 0.15f), (int) (cy - cell * 0.15f), (int) (cx - cell * 0.15f), (int) (cy + cell * 0.15f));
                        }
                    }
                    g2.setColor(DesktopCatalog.ESPRESSO_WALNUT);
                    g2.setStroke(new BasicStroke(2.5f));
                    g2.draw(new RoundRectangle2D.Float(ox, oy, s, s, 18, 18));
                    g2.dispose();
                }
            };
            radarCanvas.setOpaque(false);
            radarCanvas.addMouseListener(new MouseAdapter() {
                @Override
                public void mousePressed(MouseEvent e) {
                    if (!myReady || !oppReady || turn != ctx.myPlayerIndex || winner != null) return;
                    int s = Math.min(radarCanvas.getWidth(), radarCanvas.getHeight()) - 20;
                    int ox = (radarCanvas.getWidth() - s) / 2, oy = (radarCanvas.getHeight() - s) / 2;
                    if (e.getX() < ox || e.getX() >= ox + s || e.getY() < oy || e.getY() >= oy + s) return;
                    float cell = s / (float) n;
                    int idx = Math.min(7, (int) ((e.getY() - oy) / cell)) * n + Math.min(7, (int) ((e.getX() - ox) / cell));
                    if (myShots[idx] != 0) return;
                    boolean hit = oppFleet[idx] == 1;
                    myShots[idx] = hit ? 2 : 1;
                    ctx.sendMove(new JsonObj().put("action", "shot").put("idx", idx).put("player", ctx.myPlayerIndex));
                    int hits = countVal(myShots, 2), total = Math.max(1, countVal(oppFleet, 1));
                    if (hits >= total) { winner = ctx.myPlayerIndex; ctx.onRoundFinished(ctx.myPlayerIndex); }
                    else if (!hit) { turn = 1 - ctx.myPlayerIndex; maybeBotShot(); }
                    refresh();
                    radarCanvas.repaint();
                }
            });

            fleetCanvas = new JPanel() {
                @Override
                protected void paintComponent(Graphics g) {
                    super.paintComponent(g);
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    int s = Math.min(getWidth(), getHeight()) - 16;
                    int ox = (getWidth() - s) / 2, oy = (getHeight() - s) / 2;
                    g2.setColor(new Color(0x28, 0x47, 0x60));
                    g2.fill(new RoundRectangle2D.Float(ox, oy, s, s, 14, 14));
                    float cell = s / (float) n;
                    for (int idx = 0; idx < 64; idx++) {
                        int r = idx / n, c = idx % n;
                        if (myFleet[idx] == 1) {
                            g2.setColor(new Color(0xD5, 0xC8, 0xB5));
                            g2.fillRect((int) (ox + c * cell + 2), (int) (oy + r * cell + 2), (int) (cell - 4), (int) (cell - 4));
                        }
                        float cx = ox + c * cell + cell / 2f, cy = oy + r * cell + cell / 2f;
                        if (oppShots[idx] == 1) {
                            g2.setColor(new Color(250, 246, 240, 140));
                            float dr = cell * 0.14f;
                            g2.fill(new Ellipse2D.Float(cx - dr, cy - dr, dr * 2, dr * 2));
                        } else if (oppShots[idx] == 2) {
                            g2.setColor(DesktopCatalog.TERRACOTTA_RED);
                            float dr = cell * 0.3f;
                            g2.fill(new Ellipse2D.Float(cx - dr, cy - dr, dr * 2, dr * 2));
                        }
                    }
                    g2.dispose();
                }
            };
            fleetCanvas.setOpaque(false);

            JPanel grids = new JPanel(new GridLayout(1, 2, 12, 0));
            grids.setOpaque(false);
            grids.add(wrapTitled("Raqib radari (Nishon oling)", radarCanvas));
            grids.add(wrapTitled("Sizning flotingiz", fleetCanvas));
            add(grids, BorderLayout.CENTER);
            refresh();
        }

        private JPanel wrapTitled(String title, JPanel inner) {
            JPanel p = new JPanel(new BorderLayout(0, 4));
            p.setOpaque(false);
            JLabel l = new JLabel(title, JLabel.CENTER);
            l.setFont(DesktopCatalog.jakarta(13f, true));
            l.setForeground(DesktopCatalog.TEXT_SECONDARY);
            p.add(l, BorderLayout.NORTH);
            p.add(inner, BorderLayout.CENTER);
            return p;
        }

        private int[] randomFleet() {
            int[] g = new int[64];
            Random rnd = new Random();
            for (int sz : shipSizes) {
                for (int t = 0; t < 200; t++) {
                    boolean horiz = rnd.nextBoolean();
                    int r = rnd.nextInt(horiz ? n : n - sz + 1);
                    int c = rnd.nextInt(horiz ? n - sz + 1 : n);
                    boolean ok = true;
                    for (int k = 0; k < sz; k++) {
                        int idx = horiz ? r * n + (c + k) : (r + k) * n + c;
                        if (g[idx] != 0) { ok = false; break; }
                    }
                    if (ok) {
                        for (int k = 0; k < sz; k++) {
                            int idx = horiz ? r * n + (c + k) : (r + k) * n + c;
                            g[idx] = 1;
                        }
                        break;
                    }
                }
            }
            return g;
        }

        private static int countVal(int[] a, int v) { int c = 0; for (int x : a) if (x == v) c++; return c; }

        private void maybeBotShot() {
            if (!ctx.isBotMode || !myReady || !oppReady || turn != 1 || winner != null) return;
            botTimer = runLater(500, () -> {
                List<Integer> unk = new ArrayList<>();
                for (int i = 0; i < 64; i++) if (oppShots[i] == 0) unk.add(i);
                if (unk.isEmpty()) return;
                int target = unk.get(new Random().nextInt(unk.size()));
                boolean hit = myFleet[target] == 1;
                oppShots[target] = hit ? 2 : 1;
                if (countVal(oppShots, 2) >= countVal(myFleet, 1)) {
                    winner = 1; ctx.onRoundFinished(1);
                } else if (!hit) {
                    turn = 0;
                } else {
                    maybeBotShot();
                }
                refresh();
                fleetCanvas.repaint();
            });
        }

        private void refresh() {
            if (!myReady || !oppReady) {
                bTxt.setText(!myReady ? "Kemalaringiz joylashuvini tasdiqlang" : "Raqib kemalarini joylashtirmoqda...");
                bExt.setText("");
            } else {
                DesktopGameBridge.updateTurnBanner(banner, bTxt, bExt, turn, ctx.myPlayerIndex, winner, false, ctx.myName, ctx.opponentName, "Tegdi: " + countVal(myShots, 2) + "/14");
            }
        }

        @Override
        public void onIncomingEvent(JsonObj p) {
            String act = p.optString("action", "");
            if ("ready".equals(act)) {
                JsonArr arr = p.getJSONArray("fleet");
                for (int i = 0; i < 64; i++) oppFleet[i] = arr.getInt(i);
                oppReady = true;
                refresh();
            } else if ("shot".equals(act)) {
                int idx = p.getInt("idx"), shooter = p.getInt("player");
                if (shooter == ctx.myPlayerIndex) return;
                boolean hit = myFleet[idx] == 1;
                oppShots[idx] = hit ? 2 : 1;
                if (countVal(oppShots, 2) >= countVal(myFleet, 1)) { winner = shooter; ctx.onRoundFinished(shooter); }
                else if (!hit) turn = ctx.myPlayerIndex;
                refresh();
                fleetCanvas.repaint();
            }
        }

        @Override public void onRematch() {
            myFleet = randomFleet();
            oppFleet = ctx.isBotMode ? randomFleet() : new int[64];
            Arrays.fill(myShots, 0); Arrays.fill(oppShots, 0);
            myReady = false; oppReady = ctx.isBotMode; turn = 0; winner = null;
            readyControls.setVisible(true);
            refresh(); radarCanvas.repaint(); fleetCanvas.repaint();
        }
        @Override public void disposeGame() { if (botTimer != null) botTimer.stop(); }
    }

    // ==========================================
    // 7. DOTS AND BOXES (Nuqtalar va Chiziqlar)
    // ==========================================
    public static final class DotsAndBoxesPanel extends JPanel implements GamePanelContract {
        private final SessionContext ctx;
        private final int dots = 5, boxN = 4;
        private boolean[] hEdges = new boolean[20], vEdges = new boolean[20];
        private int[] boxes = new int[16];
        private int turn = 0;
        private Integer winner = null;
        private boolean isDraw = false;
        private final JLabel bTxt = new JLabel(), bExt = new JLabel();
        private final JPanel banner, canvas;
        private Timer botTimer;

        public DotsAndBoxesPanel(SessionContext ctx) {
            super(new BorderLayout(0, 10));
            this.ctx = ctx;
            setOpaque(false);
            Arrays.fill(boxes, -1);
            banner = DesktopGameBridge.createTurnBanner(bTxt, bExt);
            add(banner, BorderLayout.NORTH);

            canvas = new JPanel() {
                @Override
                protected void paintComponent(Graphics g) {
                    super.paintComponent(g);
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    int s = Math.min(getWidth(), getHeight()) - 24;
                    int ox = (getWidth() - s) / 2, oy = (getHeight() - s) / 2;
                    g2.setColor(new Color(0xF7, 0xF1, 0xE5));
                    g2.fill(new RoundRectangle2D.Float(ox, oy, s, s, 22, 22));
                    g2.setColor(DesktopCatalog.ESPRESSO_WALNUT);
                    g2.setStroke(new BasicStroke(2f));
                    g2.draw(new RoundRectangle2D.Float(ox, oy, s, s, 22, 22));

                    int pad = 32;
                    float step = (s - pad * 2f) / boxN;
                    float sx = ox + pad, sy = oy + pad;
                    for (int r = 0; r < boxN; r++) for (int c = 0; c < boxN; c++) {
                        int own = boxes[r * boxN + c];
                        if (own != -1) {
                            g2.setColor(own == 0 ? new Color(0xB3, 0x3F, 0x2E, 80) : new Color(0x2E, 0x5B, 0x82, 80));
                            g2.fillRect((int) (sx + c * step + 5), (int) (sy + r * step + 5), (int) (step - 10), (int) (step - 10));
                        }
                    }
                    for (int r = 0; r < dots; r++) for (int c = 0; c < boxN; c++) {
                        boolean d = hEdges[r * boxN + c];
                        g2.setColor(d ? DesktopCatalog.ESPRESSO_WALNUT : new Color(0xD7, 0xCB, 0xBB));
                        g2.setStroke(new BasicStroke(d ? 7f : 3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                        g2.drawLine((int) (sx + c * step), (int) (sy + r * step), (int) (sx + (c + 1) * step), (int) (sy + r * step));
                    }
                    for (int r = 0; r < boxN; r++) for (int c = 0; c < dots; c++) {
                        boolean d = vEdges[r * dots + c];
                        g2.setColor(d ? DesktopCatalog.ESPRESSO_WALNUT : new Color(0xD7, 0xCB, 0xBB));
                        g2.setStroke(new BasicStroke(d ? 7f : 3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                        g2.drawLine((int) (sx + c * step), (int) (sy + r * step), (int) (sx + c * step), (int) (sy + (r + 1) * step));
                    }
                    g2.setColor(DesktopCatalog.ESPRESSO_WALNUT);
                    for (int r = 0; r < dots; r++) for (int c = 0; c < dots; c++) {
                        g2.fill(new Ellipse2D.Float(sx + c * step - 6, sy + r * step - 6, 12, 12));
                    }
                    g2.dispose();
                }
            };
            canvas.setOpaque(false);
            canvas.addMouseListener(new MouseAdapter() {
                @Override
                public void mousePressed(MouseEvent e) {
                    if (turn != ctx.myPlayerIndex || winner != null || isDraw) return;
                    int s = Math.min(canvas.getWidth(), canvas.getHeight()) - 24;
                    int ox = (canvas.getWidth() - s) / 2, oy = (canvas.getHeight() - s) / 2;
                    int pad = 32;
                    float step = (s - pad * 2f) / boxN;
                    float sx = ox + pad, sy = oy + pad;
                    float bestD = Float.MAX_VALUE;
                    boolean bestH = true;
                    int bestIdx = -1;
                    for (int r = 0; r < dots; r++) for (int c = 0; c < boxN; c++) {
                        int idx = r * boxN + c;
                        if (!hEdges[idx]) {
                            float mx = sx + (c + 0.5f) * step, my = sy + r * step;
                            float d = Math.abs(e.getX() - mx) + Math.abs(e.getY() - my);
                            if (d < bestD && Math.abs(e.getX() - mx) < step * 0.55f) { bestD = d; bestH = true; bestIdx = idx; }
                        }
                    }
                    for (int r = 0; r < boxN; r++) for (int c = 0; c < dots; c++) {
                        int idx = r * dots + c;
                        if (!vEdges[idx]) {
                            float mx = sx + c * step, my = sy + (r + 0.5f) * step;
                            float d = Math.abs(e.getX() - mx) + Math.abs(e.getY() - my);
                            if (d < bestD && Math.abs(e.getY() - my) < step * 0.55f) { bestD = d; bestH = false; bestIdx = idx; }
                        }
                    }
                    if (bestIdx >= 0 && bestD < step * 0.65f) {
                        applyEdge(bestH, bestIdx, ctx.myPlayerIndex);
                        ctx.sendMove(new JsonObj().put("h", bestH).put("idx", bestIdx).put("player", ctx.myPlayerIndex));
                    }
                }
            });
            add(canvas, BorderLayout.CENTER);
            refresh();
        }

        private boolean boxCompleted(boolean[] he, boolean[] ve, int br, int bc) {
            return he[br * boxN + bc] && he[(br + 1) * boxN + bc] && ve[br * dots + bc] && ve[br * dots + (bc + 1)];
        }

        private void applyEdge(boolean isH, int idx, int player) {
            if (winner != null || isDraw) return;
            if (isH) { if (hEdges[idx]) return; hEdges[idx] = true; }
            else { if (vEdges[idx]) return; vEdges[idx] = true; }
            int scored = 0;
            for (int r = 0; r < boxN; r++) for (int c = 0; c < boxN; c++) {
                if (boxes[r * boxN + c] == -1 && boxCompleted(hEdges, vEdges, r, c)) {
                    boxes[r * boxN + c] = player; scored++;
                }
            }
            boolean done = true;
            int s0 = 0, s1 = 0;
            for (int v : boxes) { if (v == -1) done = false; else if (v == 0) s0++; else s1++; }
            if (done) {
                if (s0 == s1) { isDraw = true; ctx.onRoundFinished(null); }
                else { winner = s0 > s1 ? 0 : 1; ctx.onRoundFinished(winner); }
            } else {
                if (scored == 0) turn = 1 - player;
                if (ctx.isBotMode && turn == 1) {
                    botTimer = runLater(360, () -> {
                        List<int[]> avail = new ArrayList<>();
                        for (int i = 0; i < hEdges.length; i++) if (!hEdges[i]) avail.add(new int[]{1, i});
                        for (int i = 0; i < vEdges.length; i++) if (!vEdges[i]) avail.add(new int[]{0, i});
                        if (avail.isEmpty()) return;
                        int[] ch = null;
                        for (int[] e : avail) {
                            boolean[] th = hEdges.clone(), tv = vEdges.clone();
                            if (e[0] == 1) th[e[1]] = true; else tv[e[1]] = true;
                            for (int r = 0; r < boxN; r++) for (int c = 0; c < boxN; c++) {
                                if (boxes[r * boxN + c] == -1 && boxCompleted(th, tv, r, c)) { ch = e; break; }
                            }
                            if (ch != null) break;
                        }
                        if (ch == null) ch = avail.get(new Random().nextInt(avail.size()));
                        applyEdge(ch[0] == 1, ch[1], 1);
                    });
                }
            }
            refresh();
            canvas.repaint();
        }

        private void refresh() {
            int s0 = 0, s1 = 0;
            for (int v : boxes) { if (v == 0) s0++; else if (v == 1) s1++; }
            DesktopGameBridge.updateTurnBanner(banner, bTxt, bExt, turn, ctx.myPlayerIndex, winner, isDraw, ctx.myName, ctx.opponentName, s0 + " : " + s1);
        }

        @Override public void onIncomingEvent(JsonObj p) { applyEdge(p.getBoolean("h"), p.getInt("idx"), p.getInt("player")); }
        @Override public void onRematch() { Arrays.fill(hEdges, false); Arrays.fill(vEdges, false); Arrays.fill(boxes, -1); turn = 0; winner = null; isDraw = false; refresh(); canvas.repaint(); }
        @Override public void disposeGame() { if (botTimer != null) botTimer.stop(); }
    }

    // ==========================================
    // 8. MANKALA (Kalah)
    // ==========================================
    public static final class MankalaPanel extends JPanel implements GamePanelContract {
        private final SessionContext ctx;
        private int[] pits = initPits();
        private int turn = 0;
        private Integer winner = null;
        private boolean isDraw = false;
        private final JLabel bTxt = new JLabel(), bExt = new JLabel();
        private final JPanel banner, canvas;
        private Timer botTimer;

        public MankalaPanel(SessionContext ctx) {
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
                    int bw = Math.min(getWidth() - 24, 620), bh = Math.min(getHeight() - 24, 270);
                    int ox = (getWidth() - bw) / 2, oy = (getHeight() - bh) / 2;
                    g2.setClip(new RoundRectangle2D.Float(ox, oy, bw, bh, 32, 32));
                    if (DesktopCatalog.BG_WOOD != null) g2.drawImage(DesktopCatalog.BG_WOOD, ox, oy, bw, bh, null);
                    else { g2.setColor(DesktopCatalog.DARK_MAHOGANY); g2.fillRect(ox, oy, bw, bh); }
                    g2.setClip(null);
                    g2.setColor(DesktopCatalog.ESPRESSO_WALNUT);
                    g2.setStroke(new BasicStroke(3f));
                    g2.draw(new RoundRectangle2D.Float(ox, oy, bw, bh, 32, 32));

                    float storeW = bw * 0.12f, pitAreaW = bw - storeW * 2 - 40f;
                    drawStore(g2, ox + 12, oy + 16, storeW, bh - 32, pits[13], "P2");
                    drawStore(g2, ox + bw - 12 - storeW, oy + 16, storeW, bh - 32, pits[6], "P1");

                    float cellW = pitAreaW / 6f;
                    float startX = ox + 20 + storeW;
                    for (int i = 0; i < 6; i++) {
                        int topPit = 12 - i;
                        int botPit = i;
                        drawPit(g2, startX + i * cellW + cellW / 2f, oy + bh * 0.28f, Math.min(cellW, bh * 0.38f) * 0.38f, pits[topPit],
                            turn == 1 && ctx.myPlayerIndex == 1 && pits[topPit] > 0 && winner == null);
                        drawPit(g2, startX + i * cellW + cellW / 2f, oy + bh * 0.72f, Math.min(cellW, bh * 0.38f) * 0.38f, pits[botPit],
                            turn == 0 && ctx.myPlayerIndex == 0 && pits[botPit] > 0 && winner == null);
                    }
                    g2.dispose();
                }
            };
            canvas.setOpaque(false);
            canvas.addMouseListener(new MouseAdapter() {
                @Override
                public void mousePressed(MouseEvent e) {
                    if (turn != ctx.myPlayerIndex || winner != null || isDraw) return;
                    int bw = Math.min(canvas.getWidth() - 24, 620), bh = Math.min(canvas.getHeight() - 24, 270);
                    int ox = (canvas.getWidth() - bw) / 2, oy = (canvas.getHeight() - bh) / 2;
                    float storeW = bw * 0.12f, pitAreaW = bw - storeW * 2 - 40f, cellW = pitAreaW / 6f, startX = ox + 20 + storeW;
                    int col = (int) ((e.getX() - startX) / cellW);
                    if (col < 0 || col > 5) return;
                    boolean isTop = e.getY() < oy + bh / 2;
                    int pit = isTop ? (12 - col) : col;
                    if ((ctx.myPlayerIndex == 0 && !isTop) || (ctx.myPlayerIndex == 1 && isTop)) {
                        if (pits[pit] > 0) {
                            applySow(pit, ctx.myPlayerIndex);
                            ctx.sendMove(new JsonObj().put("pit", pit).put("player", ctx.myPlayerIndex));
                        }
                    }
                }
            });
            add(canvas, BorderLayout.CENTER);
            refresh();
        }

        private static void drawStore(Graphics2D g2, float x, float y, float w, float h, int cnt, String lbl) {
            g2.setColor(new Color(0x28, 0x17, 0x0E, 225));
            g2.fill(new RoundRectangle2D.Float(x, y, w, h, 24, 24));
            g2.setColor(DesktopCatalog.BRUSHED_BRASS);
            g2.setFont(DesktopCatalog.outfit(24f, true));
            FontMetrics fm = g2.getFontMetrics();
            String s = String.valueOf(cnt);
            g2.drawString(s, x + (w - fm.stringWidth(s)) / 2f, y + h / 2f + 10);
            g2.setColor(new Color(250, 246, 240, 170));
            g2.setFont(DesktopCatalog.jakarta(12f, true));
            fm = g2.getFontMetrics();
            g2.drawString(lbl, x + (w - fm.stringWidth(lbl)) / 2f, y + 24);
        }

        private static void drawPit(Graphics2D g2, float cx, float cy, float r, int cnt, boolean active) {
            g2.setColor(new Color(0x28, 0x17, 0x0E, 225));
            g2.fill(new Ellipse2D.Float(cx - r, cy - r, r * 2, r * 2));
            g2.setColor(active ? DesktopCatalog.BRUSHED_BRASS : new Color(0x5A, 0x3B, 0x28));
            g2.setStroke(new BasicStroke(active ? 3f : 1.5f));
            g2.draw(new Ellipse2D.Float(cx - r, cy - r, r * 2, r * 2));
            g2.setColor(DesktopCatalog.WARM_IVORY);
            g2.setFont(DesktopCatalog.outfit(18f, true));
            FontMetrics fm = g2.getFontMetrics();
            String s = String.valueOf(cnt);
            g2.drawString(s, cx - fm.stringWidth(s) / 2f, cy + fm.getAscent() / 2f - 2);
        }

        private static int[] initPits() {
            int[] p = new int[14];
            for (int i = 0; i < 14; i++) p[i] = (i == 6 || i == 13) ? 0 : 4;
            return p;
        }

        private void applySow(int pitIdx, int player) {
            if (winner != null || isDraw) return;
            int minR = player == 0 ? 0 : 7, maxR = player == 0 ? 5 : 12;
            if (pitIdx < minR || pitIdx > maxR || pits[pitIdx] <= 0) return;
            int seeds = pits[pitIdx];
            pits[pitIdx] = 0;
            int cur = pitIdx, oppStore = player == 0 ? 13 : 6, myStore = player == 0 ? 6 : 13;
            while (seeds > 0) {
                cur = (cur + 1) % 14;
                if (cur == oppStore) continue;
                pits[cur]++; seeds--;
            }
            if (cur >= minR && cur <= maxR && pits[cur] == 1) {
                int opp = 12 - cur;
                if (pits[opp] > 0) { pits[myStore] += pits[opp] + 1; pits[opp] = 0; pits[cur] = 0; }
            }
            boolean p0Empty = true, p1Empty = true;
            for (int i = 0; i <= 5; i++) if (pits[i] > 0) p0Empty = false;
            for (int i = 7; i <= 12; i++) if (pits[i] > 0) p1Empty = false;
            if (p0Empty || p1Empty) {
                for (int i = 0; i <= 5; i++) { pits[6] += pits[i]; pits[i] = 0; }
                for (int i = 7; i <= 12; i++) { pits[13] += pits[i]; pits[i] = 0; }
                if (pits[6] > pits[13]) { winner = 0; ctx.onRoundFinished(0); }
                else if (pits[13] > pits[6]) { winner = 1; ctx.onRoundFinished(1); }
                else { isDraw = true; ctx.onRoundFinished(null); }
            } else {
                if (cur != myStore) turn = 1 - player;
                if (ctx.isBotMode && turn == 1) {
                    botTimer = runLater(500, () -> {
                        List<Integer> valid = new ArrayList<>();
                        for (int i = 7; i <= 12; i++) if (pits[i] > 0) valid.add(i);
                        if (valid.isEmpty()) return;
                        int chosen = valid.stream().filter(i -> i + pits[i] == 13).findFirst()
                            .orElse(valid.stream().max((a, b2) -> Integer.compare(pits[a], pits[b2])).get());
                        applySow(chosen, 1);
                    });
                }
            }
            refresh();
            canvas.repaint();
        }

        private void refresh() {
            DesktopGameBridge.updateTurnBanner(banner, bTxt, bExt, turn, ctx.myPlayerIndex, winner, isDraw, ctx.myName, ctx.opponentName, pits[6] + " : " + pits[13]);
        }

        @Override public void onIncomingEvent(JsonObj p) { applySow(p.getInt("pit"), p.getInt("player")); }
        @Override public void onRematch() { pits = initPits(); turn = 0; winner = null; isDraw = false; refresh(); canvas.repaint(); }
        @Override public void disposeGame() { if (botTimer != null) botTimer.stop(); }
    }

    // ==========================================
    // 9. GOMOKU (Beshlik 11x11)
    // ==========================================
    public static final class GomokuPanel extends JPanel implements GamePanelContract {
        private final SessionContext ctx;
        private final int n = 11;
        private int[] board = new int[121];
        private int turn = 0;
        private Integer winner = null;
        private boolean isDraw = false;
        private final JLabel bTxt = new JLabel(), bExt = new JLabel();
        private final JPanel banner, canvas;
        private Timer botTimer;

        public GomokuPanel(SessionContext ctx) {
            super(new BorderLayout(0, 10));
            this.ctx = ctx;
            setOpaque(false);
            Arrays.fill(board, -1);
            banner = DesktopGameBridge.createTurnBanner(bTxt, bExt);
            add(banner, BorderLayout.NORTH);

            canvas = new JPanel() {
                @Override
                protected void paintComponent(Graphics g) {
                    super.paintComponent(g);
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    int s = Math.min(getWidth(), getHeight()) - 20;
                    int ox = (getWidth() - s) / 2, oy = (getHeight() - s) / 2;
                    g2.setClip(new RoundRectangle2D.Float(ox, oy, s, s, 20, 20));
                    if (DesktopCatalog.BG_WOOD != null) g2.drawImage(DesktopCatalog.BG_WOOD, ox, oy, s, s, null);
                    else { g2.setColor(DesktopCatalog.DARK_MAHOGANY); g2.fillRect(ox, oy, s, s); }
                    g2.setClip(null);
                    float cell = s / (float) n;
                    g2.setColor(new Color(0x2B, 0x1B, 0x12, 165));
                    for (int i = 0; i < n; i++) {
                        int p = (int) (ox + cell * i + cell / 2f);
                        g2.drawLine(p, (int) (oy + cell / 2f), p, (int) (oy + s - cell / 2f));
                        int py = (int) (oy + cell * i + cell / 2f);
                        g2.drawLine((int) (ox + cell / 2f), py, (int) (ox + s - cell / 2f), py);
                    }
                    for (int idx = 0; idx < n * n; idx++) {
                        int v = board[idx];
                        if (v != -1) {
                            float cx = ox + (idx % n) * cell + cell / 2f, cy = oy + (idx / n) * cell + cell / 2f;
                            DesktopArtwork.drawShadedDisc(g2, cx, cy, cell * 0.4f,
                                v == 0 ? new Color(0x3E, 0x36, 0x31) : new Color(0xFF, 0xFC, 0xF6),
                                v == 0 ? new Color(0x14, 0x0F, 0x0D) : new Color(0xD6, 0xC9, 0xB5));
                        }
                    }
                    g2.setColor(DesktopCatalog.ESPRESSO_WALNUT);
                    g2.setStroke(new BasicStroke(3f));
                    g2.draw(new RoundRectangle2D.Float(ox, oy, s, s, 20, 20));
                    g2.dispose();
                }
            };
            canvas.setOpaque(false);
            canvas.addMouseListener(new MouseAdapter() {
                @Override
                public void mousePressed(MouseEvent e) {
                    if (turn != ctx.myPlayerIndex || winner != null || isDraw) return;
                    int s = Math.min(canvas.getWidth(), canvas.getHeight()) - 20;
                    int ox = (canvas.getWidth() - s) / 2, oy = (canvas.getHeight() - s) / 2;
                    if (e.getX() < ox || e.getX() >= ox + s || e.getY() < oy || e.getY() >= oy + s) return;
                    float cell = s / (float) n;
                    int idx = Math.min(n - 1, (int) ((e.getY() - oy) / cell)) * n + Math.min(n - 1, (int) ((e.getX() - ox) / cell));
                    if (board[idx] == -1) {
                        applyGomoku(idx, ctx.myPlayerIndex);
                        ctx.sendMove(new JsonObj().put("idx", idx).put("player", ctx.myPlayerIndex));
                    }
                }
            });
            add(canvas, BorderLayout.CENTER);
            refresh();
        }

        private boolean checkFive(int[] b, int idx, int p) {
            int r = idx / n, c = idx % n;
            int[][] dirs = {{1, 0}, {0, 1}, {1, 1}, {1, -1}};
            for (int[] d : dirs) {
                int cnt = 1;
                for (int step : new int[]{1, -1}) {
                    int k = 1;
                    while (true) {
                        int nr = r + d[1] * k * step, nc = c + d[0] * k * step;
                        if (nr >= 0 && nr < n && nc >= 0 && nc < n && b[nr * n + nc] == p) { cnt++; k++; }
                        else break;
                    }
                }
                if (cnt >= 5) return true;
            }
            return false;
        }

        private void applyGomoku(int idx, int player) {
            if (board[idx] != -1 || winner != null || isDraw) return;
            board[idx] = player;
            if (checkFive(board, idx, player)) { winner = player; ctx.onRoundFinished(player); }
            else {
                boolean full = true; for (int v : board) if (v == -1) { full = false; break; }
                if (full) { isDraw = true; ctx.onRoundFinished(null); }
                else {
                    turn = 1 - player;
                    if (ctx.isBotMode && turn == 1) {
                        botTimer = runLater(360, () -> {
                            List<Integer> empty = new ArrayList<>();
                            for (int i = 0; i < board.length; i++) if (board[i] == -1) empty.add(i);
                            if (empty.isEmpty()) return;
                            int ch = -1;
                            for (int i : empty) { int[] c = board.clone(); c[i] = 1; if (checkFive(c, i, 1)) { ch = i; break; } }
                            if (ch == -1) for (int i : empty) { int[] c = board.clone(); c[i] = 0; if (checkFive(c, i, 0)) { ch = i; break; } }
                            if (ch == -1) {
                                int best = -1;
                                for (int i : empty) {
                                    int r = i / n, c = i % n, sc = 0;
                                    for (int dr = -1; dr <= 1; dr++) for (int dc = -1; dc <= 1; dc++) {
                                        int nr = r + dr, nc = c + dc;
                                        if (nr >= 0 && nr < n && nc >= 0 && nc < n) {
                                            if (board[nr * n + nc] == 1) sc += 3;
                                            else if (board[nr * n + nc] == 0) sc += 2;
                                        }
                                    }
                                    if (sc > best) { best = sc; ch = i; }
                                }
                            }
                            if (ch == -1) ch = (n / 2) * n + (n / 2);
                            applyGomoku(ch, 1);
                        });
                    }
                }
            }
            refresh(); canvas.repaint();
        }

        private void refresh() { DesktopGameBridge.updateTurnBanner(banner, bTxt, bExt, turn, ctx.myPlayerIndex, winner, isDraw, ctx.myName, ctx.opponentName, ""); }
        @Override public void onIncomingEvent(JsonObj p) { applyGomoku(p.getInt("idx"), p.getInt("player")); }
        @Override public void onRematch() { Arrays.fill(board, -1); turn = 0; winner = null; isDraw = false; refresh(); canvas.repaint(); }
        @Override public void disposeGame() { if (botTimer != null) botTimer.stop(); }
    }

    // ==========================================
    // 10. NIM STONES (Toshlar Oʻyini)
    // ==========================================
    public static final class NimPanel extends JPanel implements GamePanelContract {
        private final SessionContext ctx;
        private int[] rows = {1, 3, 5, 7};
        private int turn = 0;
        private Integer winner = null;
        private final JLabel bTxt = new JLabel(), bExt = new JLabel();
        private final JPanel banner, rowsPanel;
        private Timer botTimer;

        public NimPanel(SessionContext ctx) {
            super(new BorderLayout(0, 10));
            this.ctx = ctx;
            setOpaque(false);
            banner = DesktopGameBridge.createTurnBanner(bTxt, bExt);
            add(banner, BorderLayout.NORTH);

            rowsPanel = new JPanel(new GridLayout(4, 1, 0, 14));
            rowsPanel.setBackground(DesktopCatalog.TOASTED_PARCHMENT);
            rowsPanel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(DesktopCatalog.SOFT_STONE, 2),
                BorderFactory.createEmptyBorder(24, 24, 24, 24)
            ));
            add(rowsPanel, BorderLayout.CENTER);
            rebuild();
        }

        private void rebuild() {
            rowsPanel.removeAll();
            boolean canTap = turn == ctx.myPlayerIndex && winner == null;
            for (int r = 0; r < 4; r++) {
                final int rowIdx = r;
                int count = rows[r];
                JPanel row = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 8));
                row.setOpaque(false);
                if (count == 0) {
                    JLabel empty = new JLabel("Boʻsh qator");
                    empty.setFont(DesktopCatalog.jakarta(13f, false));
                    empty.setForeground(DesktopCatalog.TEXT_SECONDARY);
                    row.add(empty);
                } else {
                    for (int i = 0; i < count; i++) {
                        final int take = count - i;
                        JButton b = DesktopGameBridge.createStyledButton(
                            String.valueOf(take),
                            r % 2 == 0 ? DesktopCatalog.BRUSHED_BRASS : DesktopCatalog.TERRACOTTA_RED,
                            DesktopCatalog.WARM_IVORY
                        );
                        b.setEnabled(canTap);
                        b.addActionListener(e -> {
                            applyTake(rowIdx, take, ctx.myPlayerIndex);
                            ctx.sendMove(new JsonObj().put("row", rowIdx).put("take", take).put("player", ctx.myPlayerIndex));
                        });
                        row.add(b);
                    }
                }
                rowsPanel.add(row);
            }
            rowsPanel.revalidate();
            rowsPanel.repaint();
            DesktopGameBridge.updateTurnBanner(banner, bTxt, bExt, turn, ctx.myPlayerIndex, winner, false, ctx.myName, ctx.opponentName, "");
        }

        private void applyTake(int rowIdx, int take, int player) {
            if (winner != null || rowIdx < 0 || rowIdx > 3 || take <= 0 || take > rows[rowIdx]) return;
            rows[rowIdx] -= take;
            int sum = rows[0] + rows[1] + rows[2] + rows[3];
            if (sum == 0) { winner = player; ctx.onRoundFinished(player); }
            else {
                turn = 1 - player;
                if (ctx.isBotMode && turn == 1) {
                    botTimer = runLater(450, () -> {
                        int xor = rows[0] ^ rows[1] ^ rows[2] ^ rows[3];
                        int cr = -1, ct = 1;
                        if (xor != 0) {
                            for (int r = 0; r < 4; r++) {
                                int t = rows[r] ^ xor;
                                if (t < rows[r]) { cr = r; ct = rows[r] - t; break; }
                            }
                        }
                        if (cr == -1) {
                            for (int r = 0; r < 4; r++) if (rows[r] > 0) { cr = r; ct = 1; break; }
                        }
                        if (cr >= 0) applyTake(cr, ct, 1);
                    });
                }
            }
            rebuild();
        }

        @Override public void onIncomingEvent(JsonObj p) { applyTake(p.getInt("row"), p.getInt("take"), p.getInt("player")); }
        @Override public void onRematch() { rows = new int[]{1, 3, 5, 7}; turn = 0; winner = null; rebuild(); }
        @Override public void disposeGame() { if (botTimer != null) botTimer.stop(); }
    }
}

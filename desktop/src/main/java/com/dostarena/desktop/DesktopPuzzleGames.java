package com.dostarena.desktop;

import com.dostarena.desktop.DesktopGameBridge.GamePanelContract;
import com.dostarena.desktop.DesktopGameBridge.SessionContext;
import com.dostarena.desktop.DesktopJson.JsonArr;
import com.dostarena.desktop.DesktopJson.JsonObj;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.Timer;

public final class DesktopPuzzleGames {

    private static Timer runLater(int ms, Runnable r) {
        Timer t = new Timer(ms, e -> r.run());
        t.setRepeats(false);
        t.start();
        return t;
    }

    // ==========================================
    // 11. HEX (Olti Burchak 7x7)
    // ==========================================
    public static final class HexPanel extends JPanel implements GamePanelContract {
        private final SessionContext ctx;
        private final int n = 7;
        private int[] board = new int[49];
        private int turn = 0;
        private Integer winner = null;
        private final JLabel bTxt = new JLabel(), bExt = new JLabel();
        private final JPanel banner, canvas;
        private final List<int[]> cellCenters = new ArrayList<>();
        private Timer botTimer;

        public HexPanel(SessionContext ctx) {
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
                    int w = Math.min(getWidth() - 20, 560), h = Math.min(getHeight() - 20, 480);
                    int ox = (getWidth() - w) / 2, oy = (getHeight() - h) / 2;
                    g2.setColor(new Color(0xED, 0xE3, 0xD4));
                    g2.fill(new RoundRectangle2D.Float(ox, oy, w, h, 20, 20));
                    g2.setColor(DesktopCatalog.ESPRESSO_WALNUT);
                    g2.setStroke(new BasicStroke(2f));
                    g2.draw(new RoundRectangle2D.Float(ox, oy, w, h, 20, 20));

                    cellCenters.clear();
                    float hexR = w / (n * 2.75f);
                    float hexW = (float) (Math.sqrt(3.0) * hexR);
                    float startX = ox + w * 0.14f, startY = oy + h * 0.18f;

                    g2.setColor(DesktopCatalog.TERRACOTTA_RED);
                    g2.setStroke(new BasicStroke(5f));
                    g2.drawLine((int) startX, (int) (startY - hexR * 1.15f), (int) (startX + (n - 1) * hexW), (int) (startY - hexR * 1.15f));
                    g2.drawLine((int) (startX + (n - 1) * hexW * 0.5f), (int) (startY + (n - 1) * hexR * 1.5f + hexR * 1.15f),
                        (int) (startX + (n - 1) * hexW * 1.5f), (int) (startY + (n - 1) * hexR * 1.5f + hexR * 1.15f));

                    for (int r = 0; r < n; r++) for (int c = 0; c < n; c++) {
                        int idx = r * n + c;
                        int cx = (int) (startX + c * hexW + r * (hexW * 0.5f));
                        int cy = (int) (startY + r * (hexR * 1.5f));
                        cellCenters.add(new int[]{idx, cx, cy});
                        int v = board[idx];
                        Color fill = v == 0 ? DesktopCatalog.TERRACOTTA_RED : v == 1 ? DesktopCatalog.COBALT_SLATE : new Color(0xFC, 0xF8, 0xF2);
                        Path2D.Float path = new Path2D.Float();
                        for (int i = 0; i < 6; i++) {
                            double a = (Math.PI / 3.0 * i) - Math.PI / 6.0;
                            float px = cx + (float) (hexR * 0.92f * Math.cos(a));
                            float py = cy + (float) (hexR * 0.92f * Math.sin(a));
                            if (i == 0) path.moveTo(px, py); else path.lineTo(px, py);
                        }
                        path.closePath();
                        g2.setColor(fill);
                        g2.fill(path);
                        g2.setColor(new Color(0x23, 0x18, 0x12, 110));
                        g2.setStroke(new BasicStroke(1.5f));
                        g2.draw(path);
                    }
                    g2.dispose();
                }
            };
            canvas.setOpaque(false);
            canvas.addMouseListener(new MouseAdapter() {
                @Override
                public void mousePressed(MouseEvent e) {
                    if (turn != ctx.myPlayerIndex || winner != null) return;
                    double bestD = Double.MAX_VALUE;
                    int bestIdx = -1;
                    for (int[] cc : cellCenters) {
                        double d = Math.hypot(e.getX() - cc[1], e.getY() - cc[2]);
                        if (d < bestD) { bestD = d; bestIdx = cc[0]; }
                    }
                    if (bestIdx >= 0 && bestD < 36 && board[bestIdx] == -1) {
                        applyHex(bestIdx, ctx.myPlayerIndex);
                        ctx.sendMove(new JsonObj().put("idx", bestIdx).put("player", ctx.myPlayerIndex));
                    }
                }
            });
            add(canvas, BorderLayout.CENTER);
            refresh();
        }

        private List<int[]> neighbors(int r, int c) {
            int[][] cand = {{r - 1, c}, {r - 1, c + 1}, {r, c - 1}, {r, c + 1}, {r + 1, c - 1}, {r + 1, c}};
            List<int[]> res = new ArrayList<>();
            for (int[] p : cand) if (p[0] >= 0 && p[0] < n && p[1] >= 0 && p[1] < n) res.add(p);
            return res;
        }

        private boolean hasPath(int[] b, int player) {
            boolean[] vis = new boolean[n * n];
            ArrayDeque<int[]> q = new ArrayDeque<>();
            if (player == 0) {
                for (int c = 0; c < n; c++) if (b[c] == 0) { q.add(new int[]{0, c}); vis[c] = true; }
                while (!q.isEmpty()) {
                    int[] cur = q.removeFirst();
                    if (cur[0] == n - 1) return true;
                    for (int[] nb : neighbors(cur[0], cur[1])) {
                        int ni = nb[0] * n + nb[1];
                        if (!vis[ni] && b[ni] == 0) { vis[ni] = true; q.add(nb); }
                    }
                }
            } else {
                for (int r = 0; r < n; r++) if (b[r * n] == 1) { q.add(new int[]{r, 0}); vis[r * n] = true; }
                while (!q.isEmpty()) {
                    int[] cur = q.removeFirst();
                    if (cur[1] == n - 1) return true;
                    for (int[] nb : neighbors(cur[0], cur[1])) {
                        int ni = nb[0] * n + nb[1];
                        if (!vis[ni] && b[ni] == 1) { vis[ni] = true; q.add(nb); }
                    }
                }
            }
            return false;
        }

        private void applyHex(int idx, int player) {
            if (board[idx] != -1 || winner != null) return;
            board[idx] = player;
            if (hasPath(board, player)) { winner = player; ctx.onRoundFinished(player); }
            else {
                turn = 1 - player;
                if (ctx.isBotMode && turn == 1) {
                    botTimer = runLater(380, () -> {
                        List<Integer> empty = new ArrayList<>();
                        for (int i = 0; i < board.length; i++) if (board[i] == -1) empty.add(i);
                        if (empty.isEmpty()) return;
                        int ch = -1;
                        for (int i : empty) { int[] c = board.clone(); c[i] = 1; if (hasPath(c, 1)) { ch = i; break; } }
                        if (ch == -1) for (int i : empty) { int[] c = board.clone(); c[i] = 0; if (hasPath(c, 0)) { ch = i; break; } }
                        if (ch == -1) ch = empty.stream().min((a, b2) -> Integer.compare(Math.abs(a / n - n / 2) + Math.abs(a % n - n / 2), Math.abs(b2 / n - n / 2) + Math.abs(b2 % n - n / 2))).get();
                        applyHex(ch, 1);
                    });
                }
            }
            refresh();
            canvas.repaint();
        }

        private void refresh() { DesktopGameBridge.updateTurnBanner(banner, bTxt, bExt, turn, ctx.myPlayerIndex, winner, false, ctx.myName, ctx.opponentName, "Qizil: Tepa-Past | Koʻk: Chap-Oʻng"); }
        @Override public void onIncomingEvent(JsonObj p) { applyHex(p.getInt("idx"), p.getInt("player")); }
        @Override public void onRematch() { Arrays.fill(board, -1); turn = 0; winner = null; refresh(); canvas.repaint(); }
        @Override public void disposeGame() { if (botTimer != null) botTimer.stop(); }
    }

    // ==========================================
    // 12. DOMINO (Klassik Domino)
    // ==========================================
    public static final class DominoPanel extends JPanel implements GamePanelContract {
        private static final class Tile {
            final int a, b;
            Tile(int a, int b) { this.a = a; this.b = b; }
            Tile flipped() { return new Tile(b, a); }
        }

        private final SessionContext ctx;
        private List<Tile> myHand = new ArrayList<>(), oppHand = new ArrayList<>(), boneyard = new ArrayList<>(), chain = new ArrayList<>();
        private int turn = 0;
        private Integer winner = null;
        private boolean isDraw = false;
        private final JLabel bTxt = new JLabel(), bExt = new JLabel();
        private final JPanel banner, chainPanel, handPanel;
        private final JButton drawBtn;
        private Timer botTimer;

        public DominoPanel(SessionContext ctx) {
            super(new BorderLayout(0, 10));
            this.ctx = ctx;
            setOpaque(false);
            banner = DesktopGameBridge.createTurnBanner(bTxt, bExt);
            add(banner, BorderLayout.NORTH);

            chainPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 8, 24));
            chainPanel.setBackground(DesktopCatalog.FOREST_EMERALD);
            chainPanel.setBorder(BorderFactory.createLineBorder(DesktopCatalog.ESPRESSO_WALNUT, 3));
            add(new JScrollPane(chainPanel), BorderLayout.CENTER);

            JPanel bottom = new JPanel(new BorderLayout(0, 8));
            bottom.setOpaque(false);
            drawBtn = DesktopGameBridge.createStyledButton("Zaxiradan olish", DesktopCatalog.WARM_LINEN, DesktopCatalog.TEXT_PRIMARY);
            drawBtn.addActionListener(e -> {
                if (turn != ctx.myPlayerIndex || winner != null) return;
                if (!boneyard.isEmpty()) {
                    drawOne(ctx.myPlayerIndex);
                    ctx.sendMove(new JsonObj().put("action", "draw").put("player", ctx.myPlayerIndex));
                } else {
                    turn = 1 - ctx.myPlayerIndex;
                    ctx.sendMove(new JsonObj().put("action", "pass").put("player", ctx.myPlayerIndex));
                    refreshUI();
                    maybeBotTurn();
                }
            });
            JPanel btnWrap = new JPanel(new FlowLayout(FlowLayout.CENTER));
            btnWrap.setOpaque(false);
            btnWrap.add(drawBtn);

            handPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 8, 8));
            handPanel.setOpaque(false);
            bottom.add(btnWrap, BorderLayout.NORTH);
            bottom.add(new JScrollPane(handPanel), BorderLayout.CENTER);
            add(bottom, BorderLayout.SOUTH);

            if (ctx.isBotMode || ctx.isHost) dealFresh();
            else refreshUI();
        }

        private void dealFresh() {
            List<Tile> deck = new ArrayList<>();
            for (int i = 0; i <= 6; i++) for (int j = i; j <= 6; j++) deck.add(new Tile(i, j));
            Collections.shuffle(deck);
            myHand = new ArrayList<>(ctx.myPlayerIndex == 0 ? deck.subList(0, 7) : deck.subList(7, 14));
            oppHand = new ArrayList<>(ctx.myPlayerIndex == 0 ? deck.subList(7, 14) : deck.subList(0, 7));
            boneyard = new ArrayList<>(deck.subList(14, deck.size()));
            chain.clear();
            turn = 0; winner = null; isDraw = false;
            if (!ctx.isBotMode && ctx.isHost) {
                JsonArr arr = new JsonArr();
                for (Tile t : deck) arr.put(new JsonObj().put("a", t.a).put("b", t.b));
                ctx.sendMove(new JsonObj().put("action", "deal").put("deck", arr));
            }
            refreshUI();
        }

        private void applyPlay(Tile t, boolean atEnd, int player) {
            if (winner != null || isDraw) return;
            if (chain.isEmpty()) chain.add(t);
            else if (!atEnd) {
                int left = chain.get(0).a;
                chain.add(0, t.b == left ? t : t.flipped());
            } else {
                int right = chain.get(chain.size() - 1).b;
                chain.add(t.a == right ? t : t.flipped());
            }
            List<Tile> hand = (player == ctx.myPlayerIndex) ? myHand : oppHand;
            for (int i = 0; i < hand.size(); i++) {
                Tile x = hand.get(i);
                if ((x.a == t.a && x.b == t.b) || (x.a == t.b && x.b == t.a)) { hand.remove(i); break; }
            }
            if (hand.isEmpty()) { winner = player; ctx.onRoundFinished(player); }
            else { turn = 1 - player; maybeBotTurn(); }
            refreshUI();
        }

        private void drawOne(int player) {
            if (boneyard.isEmpty()) { turn = 1 - player; refreshUI(); maybeBotTurn(); return; }
            Tile t = boneyard.remove(0);
            if (player == ctx.myPlayerIndex) myHand.add(t); else oppHand.add(t);
            refreshUI();
            maybeBotTurn();
        }

        private void maybeBotTurn() {
            if (!ctx.isBotMode || turn != 1 || winner != null || isDraw) return;
            botTimer = runLater(500, () -> {
                if (chain.isEmpty() && !oppHand.isEmpty()) { applyPlay(oppHand.get(0), true, 1); return; }
                int l = chain.get(0).a, r = chain.get(chain.size() - 1).b;
                for (Tile t : oppHand) if (t.a == r || t.b == r) { applyPlay(t, true, 1); return; }
                for (Tile t : oppHand) if (t.a == l || t.b == l) { applyPlay(t, false, 1); return; }
                if (!boneyard.isEmpty()) { drawOne(1); return; }
                boolean myCan = myHand.stream().anyMatch(t -> t.a == l || t.b == l || t.a == r || t.b == r);
                if (!myCan) {
                    int s0 = myHand.stream().mapToInt(t -> t.a + t.b).sum();
                    int s1 = oppHand.stream().mapToInt(t -> t.a + t.b).sum();
                    if (s0 < s1) { winner = 0; ctx.onRoundFinished(0); }
                    else if (s1 < s0) { winner = 1; ctx.onRoundFinished(1); }
                    else { isDraw = true; ctx.onRoundFinished(null); }
                } else turn = 0;
                refreshUI();
            });
        }

        private void refreshUI() {
            chainPanel.removeAll();
            if (chain.isEmpty()) {
                JLabel lbl = new JLabel("Birinchi domino toshini qoʻying");
                lbl.setFont(DesktopCatalog.outfit(16f, true));
                lbl.setForeground(DesktopCatalog.WARM_IVORY);
                chainPanel.add(lbl);
            } else {
                for (Tile t : chain) {
                    JPanel tp = new JPanel(new FlowLayout(FlowLayout.CENTER, 6, 6));
                    tp.setBackground(DesktopCatalog.WARM_IVORY);
                    tp.setBorder(BorderFactory.createLineBorder(DesktopCatalog.ESPRESSO_WALNUT, 1));
                    JLabel l = new JLabel(t.a + " | " + t.b);
                    l.setFont(DesktopCatalog.mono(15f, true));
                    l.setForeground(DesktopCatalog.ESPRESSO_WALNUT);
                    tp.add(l);
                    chainPanel.add(tp);
                }
            }
            handPanel.removeAll();
            for (Tile t : myHand) {
                boolean canL = chain.isEmpty() || t.a == chain.get(0).a || t.b == chain.get(0).a;
                boolean canR = chain.isEmpty() || t.a == chain.get(chain.size() - 1).b || t.b == chain.get(chain.size() - 1).b;
                boolean playable = turn == ctx.myPlayerIndex && winner == null && (canL || canR);
                JButton tb = DesktopGameBridge.createStyledButton(t.a + " / " + t.b, playable ? DesktopCatalog.WARM_IVORY : DesktopCatalog.WARM_LINEN, DesktopCatalog.ESPRESSO_WALNUT);
                tb.setEnabled(playable);
                tb.addActionListener(e -> {
                    boolean putEnd = canR;
                    applyPlay(t, putEnd, ctx.myPlayerIndex);
                    ctx.sendMove(new JsonObj().put("action", "play").put("a", t.a).put("b", t.b).put("end", putEnd).put("player", ctx.myPlayerIndex));
                });
                handPanel.add(tb);
            }
            drawBtn.setText(boneyard.isEmpty() ? "Oʻtkazib yuborish" : "Zaxiradan olish (" + boneyard.size() + ")");
            drawBtn.setEnabled(turn == ctx.myPlayerIndex && winner == null);
            DesktopGameBridge.updateTurnBanner(banner, bTxt, bExt, turn, ctx.myPlayerIndex, winner, isDraw, ctx.myName, ctx.opponentName, "Raqibda: " + oppHand.size() + " | Zaxira: " + boneyard.size());
            chainPanel.revalidate(); chainPanel.repaint();
            handPanel.revalidate(); handPanel.repaint();
        }

        @Override
        public void onIncomingEvent(JsonObj p) {
            String act = p.optString("action", "");
            if ("deal".equals(act)) {
                JsonArr arr = p.getJSONArray("deck");
                List<Tile> deck = new ArrayList<>();
                for (int i = 0; i < arr.length(); i++) { JsonObj o = arr.getJSONObject(i); deck.add(new Tile(o.getInt("a"), o.getInt("b"))); }
                myHand = new ArrayList<>(deck.subList(7, 14));
                oppHand = new ArrayList<>(deck.subList(0, 7));
                boneyard = new ArrayList<>(deck.subList(14, deck.size()));
                chain.clear(); turn = 0; winner = null; isDraw = false;
                refreshUI();
            } else if ("play".equals(act)) applyPlay(new Tile(p.getInt("a"), p.getInt("b")), p.getBoolean("end"), p.getInt("player"));
            else if ("draw".equals(act)) drawOne(p.getInt("player"));
            else if ("pass".equals(act)) { turn = 1 - p.getInt("player"); refreshUI(); }
        }

        @Override public void onRematch() { if (ctx.isBotMode || ctx.isHost) dealFresh(); }
        @Override public void disposeGame() { if (botTimer != null) botTimer.stop(); }
    }

    // ==========================================
    // 13. MEMORY MATCH DUEL (Xotira Kartalari 4x5)
    // ==========================================
    public static final class MemoryDuelPanel extends JPanel implements GamePanelContract {
        private static final String[] SYMBOLS = {"\u2600", "\u263E", "\u2605", "\u2693", "\u265B", "\u2756", "\u2618", "\u273F", "\u2694", "\u2691"};
        private final SessionContext ctx;
        private int[] deck = new int[20];
        private boolean[] matched = new boolean[20];
        private final List<Integer> flipped = new ArrayList<>();
        private final int[] scores = {0, 0};
        private int turn = 0;
        private Integer winner = null;
        private boolean isDraw = false, resolving = false;
        private final Map<Integer, Integer> botMem = new HashMap<>();
        private final JLabel bTxt = new JLabel(), bExt = new JLabel();
        private final JPanel banner, grid;
        private final JButton[] cards = new JButton[20];
        private Timer resolveTimer, botTimer;

        public MemoryDuelPanel(SessionContext ctx) {
            super(new BorderLayout(0, 10));
            this.ctx = ctx;
            setOpaque(false);
            banner = DesktopGameBridge.createTurnBanner(bTxt, bExt);
            add(banner, BorderLayout.NORTH);

            grid = new JPanel(new GridLayout(5, 4, 8, 8));
            grid.setOpaque(false);
            for (int i = 0; i < 20; i++) {
                final int idx = i;
                JButton b = DesktopGameBridge.createStyledButton("\u2756", DesktopCatalog.DEEP_CRIMSON, DesktopCatalog.BRUSHED_BRASS);
                b.setFont(new Font("SansSerif", Font.BOLD, 24));
                b.addActionListener(e -> {
                    if (turn == ctx.myPlayerIndex && !resolving && !matched[idx] && !flipped.contains(idx) && winner == null) {
                        flipCard(idx, ctx.myPlayerIndex);
                        ctx.sendMove(new JsonObj().put("action", "flip").put("idx", idx).put("player", ctx.myPlayerIndex));
                    }
                });
                cards[i] = b;
                grid.add(b);
            }
            add(grid, BorderLayout.CENTER);
            if (ctx.isBotMode || ctx.isHost) dealFresh();
            else refreshUI();
        }

        private void dealFresh() {
            List<Integer> list = new ArrayList<>();
            for (int i = 0; i < 10; i++) { list.add(i); list.add(i); }
            Collections.shuffle(list);
            for (int i = 0; i < 20; i++) deck[i] = list.get(i);
            Arrays.fill(matched, false);
            flipped.clear(); scores[0] = 0; scores[1] = 0; turn = 0; winner = null; isDraw = false; resolving = false;
            botMem.clear();
            if (!ctx.isBotMode && ctx.isHost) {
                JsonArr arr = new JsonArr();
                for (int v : deck) arr.put(v);
                ctx.sendMove(new JsonObj().put("action", "deck").put("arr", arr));
            }
            refreshUI();
        }

        private void flipCard(int idx, int player) {
            if (resolving || matched[idx] || flipped.contains(idx) || winner != null || isDraw) return;
            botMem.put(idx, deck[idx]);
            flipped.add(idx);
            refreshUI();
            if (flipped.size() == 2) {
                resolving = true;
                int a = flipped.get(0), b = flipped.get(1);
                resolveTimer = runLater(650, () -> {
                    if (deck[a] == deck[b]) {
                        matched[a] = true; matched[b] = true;
                        scores[player]++;
                        flipped.clear();
                        boolean allDone = true;
                        for (boolean m : matched) if (!m) { allDone = false; break; }
                        if (allDone) {
                            if (scores[0] > scores[1]) { winner = 0; ctx.onRoundFinished(0); }
                            else if (scores[1] > scores[0]) { winner = 1; ctx.onRoundFinished(1); }
                            else { isDraw = true; ctx.onRoundFinished(null); }
                        }
                    } else {
                        flipped.clear();
                        turn = 1 - player;
                    }
                    resolving = false;
                    refreshUI();
                    maybeBotTurn();
                });
            }
        }

        private void maybeBotTurn() {
            if (!ctx.isBotMode || turn != 1 || resolving || !flipped.isEmpty() || winner != null || isDraw) return;
            botTimer = runLater(450, () -> {
                List<Integer> avail = new ArrayList<>();
                for (int i = 0; i < 20; i++) if (!matched[i]) avail.add(i);
                if (avail.size() < 2) return;
                int c1 = avail.get(new Random().nextInt(avail.size()));
                flipCard(c1, 1);
                runLater(380, () -> {
                    int sym = deck[c1];
                    int partner = -1;
                    for (int i : avail) if (i != c1 && Integer.valueOf(sym).equals(botMem.get(i))) { partner = i; break; }
                    if (partner == -1) {
                        List<Integer> rest = new ArrayList<>(avail);
                        rest.remove(Integer.valueOf(c1));
                        partner = rest.get(new Random().nextInt(rest.size()));
                    }
                    flipCard(partner, 1);
                });
            });
        }

        private void refreshUI() {
            for (int i = 0; i < 20; i++) {
                boolean shown = matched[i] || flipped.contains(i);
                JButton b = cards[i];
                if (matched[i]) {
                    b.setText(SYMBOLS[deck[i]]);
                    b.setBackground(DesktopCatalog.EMERALD_LIGHT);
                    b.setForeground(DesktopCatalog.FOREST_EMERALD);
                } else if (shown) {
                    b.setText(SYMBOLS[deck[i]]);
                    b.setBackground(DesktopCatalog.WARM_IVORY);
                    b.setForeground(DesktopCatalog.ESPRESSO_WALNUT);
                } else {
                    b.setText("\u2756");
                    b.setBackground(DesktopCatalog.DEEP_CRIMSON);
                    b.setForeground(DesktopCatalog.BRUSHED_BRASS);
                }
            }
            DesktopGameBridge.updateTurnBanner(banner, bTxt, bExt, turn, ctx.myPlayerIndex, winner, isDraw, ctx.myName, ctx.opponentName, scores[0] + " : " + scores[1]);
        }

        @Override
        public void onIncomingEvent(JsonObj p) {
            String act = p.optString("action", "");
            if ("deck".equals(act)) {
                JsonArr arr = p.getJSONArray("arr");
                for (int i = 0; i < 20; i++) deck[i] = arr.getInt(i);
                Arrays.fill(matched, false); flipped.clear(); scores[0] = 0; scores[1] = 0; turn = 0; winner = null; isDraw = false; resolving = false;
                refreshUI();
            } else if ("flip".equals(act)) {
                flipCard(p.getInt("idx"), p.getInt("player"));
            }
        }
        @Override public void onRematch() { if (ctx.isBotMode || ctx.isHost) dealFresh(); }
        @Override public void disposeGame() { if (resolveTimer != null) resolveTimer.stop(); if (botTimer != null) botTimer.stop(); }
    }

    // ==========================================
    // 14. MINESWEEPER DUEL (Minalar Maydoni 8x8)
    // ==========================================
    public static final class MinesweeperDuelPanel extends JPanel implements GamePanelContract {
        private final SessionContext ctx;
        private final int n = 8, mineCount = 12;
        private boolean[] mines = new boolean[64], revealed = new boolean[64];
        private int[] flaggedBy = new int[64], scores = {0, 0};
        private int turn = 0;
        private boolean flagMode = false;
        private Integer winner = null;
        private boolean isDraw = false;
        private final JLabel bTxt = new JLabel(), bExt = new JLabel();
        private final JPanel banner, grid;
        private final JButton[] cells = new JButton[64];
        private final JButton openModeBtn, flagModeBtn;
        private Timer botTimer;

        public MinesweeperDuelPanel(SessionContext ctx) {
            super(new BorderLayout(0, 10));
            this.ctx = ctx;
            setOpaque(false);
            Arrays.fill(flaggedBy, -1);

            JPanel top = new JPanel(new BorderLayout(0, 6));
            top.setOpaque(false);
            banner = DesktopGameBridge.createTurnBanner(bTxt, bExt);
            JPanel modeRow = new JPanel(new FlowLayout(FlowLayout.CENTER, 8, 0));
            modeRow.setOpaque(false);
            openModeBtn = DesktopGameBridge.createStyledButton("Katak ochish (+1)", DesktopCatalog.FOREST_EMERALD, Color.WHITE);
            flagModeBtn = DesktopGameBridge.createStyledButton("Bayroq qoʻyish (+2)", DesktopCatalog.WARM_LINEN, DesktopCatalog.TEXT_PRIMARY);
            openModeBtn.addActionListener(e -> setFlagMode(false));
            flagModeBtn.addActionListener(e -> setFlagMode(true));
            modeRow.add(openModeBtn); modeRow.add(flagModeBtn);
            top.add(banner, BorderLayout.NORTH);
            top.add(modeRow, BorderLayout.SOUTH);
            add(top, BorderLayout.NORTH);

            grid = new JPanel(new GridLayout(n, n, 4, 4));
            grid.setBackground(new Color(0x3E, 0x46, 0x4D));
            grid.setBorder(BorderFactory.createEmptyBorder(6, 6, 6, 6));
            for (int i = 0; i < 64; i++) {
                final int idx = i;
                JButton b = DesktopGameBridge.createStyledButton("", new Color(0x5D, 0x67, 0x70), DesktopCatalog.ESPRESSO_WALNUT);
                b.setBorder(BorderFactory.createEmptyBorder(2, 2, 2, 2));
                b.addActionListener(e -> {
                    if (turn == ctx.myPlayerIndex && winner == null && !isDraw) {
                        applyAction(idx, flagMode, ctx.myPlayerIndex);
                        ctx.sendMove(new JsonObj().put("action", "act").put("idx", idx).put("flag", flagMode).put("player", ctx.myPlayerIndex));
                    }
                });
                cells[i] = b;
                grid.add(b);
            }
            add(grid, BorderLayout.CENTER);
            if (ctx.isBotMode || ctx.isHost) dealFresh();
            else refreshUI();
        }

        private void setFlagMode(boolean f) {
            flagMode = f;
            openModeBtn.setBackground(!f ? DesktopCatalog.FOREST_EMERALD : DesktopCatalog.WARM_LINEN);
            openModeBtn.setForeground(!f ? Color.WHITE : DesktopCatalog.TEXT_PRIMARY);
            flagModeBtn.setBackground(f ? DesktopCatalog.FOREST_EMERALD : DesktopCatalog.WARM_LINEN);
            flagModeBtn.setForeground(f ? Color.WHITE : DesktopCatalog.TEXT_PRIMARY);
        }

        private void dealFresh() {
            Arrays.fill(mines, false); Arrays.fill(revealed, false); Arrays.fill(flaggedBy, -1);
            scores[0] = 0; scores[1] = 0; turn = 0; winner = null; isDraw = false;
            List<Integer> ids = new ArrayList<>();
            for (int i = 0; i < 64; i++) ids.add(i);
            Collections.shuffle(ids);
            for (int i = 0; i < mineCount; i++) mines[ids.get(i)] = true;
            if (!ctx.isBotMode && ctx.isHost) {
                JsonArr arr = new JsonArr();
                for (boolean m : mines) arr.put(m ? 1 : 0);
                ctx.sendMove(new JsonObj().put("action", "mines").put("arr", arr));
            }
            refreshUI();
        }

        private int adjCount(int idx) {
            int r = idx / n, c = idx % n, cnt = 0;
            for (int dr = -1; dr <= 1; dr++) for (int dc = -1; dc <= 1; dc++) {
                if (dr == 0 && dc == 0) continue;
                int nr = r + dr, nc = c + dc;
                if (nr >= 0 && nr < n && nc >= 0 && nc < n && mines[nr * n + nc]) cnt++;
            }
            return cnt;
        }

        private void applyAction(int idx, boolean isFlag, int player) {
            if (winner != null || isDraw || revealed[idx] || flaggedBy[idx] != -1) return;
            if (isFlag) {
                if (mines[idx]) { flaggedBy[idx] = player; scores[player] += 2; }
                else { revealed[idx] = true; scores[player] = Math.max(0, scores[player] - 1); }
            } else {
                if (mines[idx]) { flaggedBy[idx] = 2; scores[player] = Math.max(0, scores[player] - 3); }
                else {
                    ArrayDeque<Integer> q = new ArrayDeque<>();
                    q.add(idx);
                    while (!q.isEmpty()) {
                        int cur = q.removeFirst();
                        if (revealed[cur] || mines[cur]) continue;
                        revealed[cur] = true; scores[player]++;
                        if (adjCount(cur) == 0) {
                            int r = cur / n, c = cur % n;
                            for (int dr = -1; dr <= 1; dr++) for (int dc = -1; dc <= 1; dc++) {
                                int nr = r + dr, nc = c + dc;
                                if (nr >= 0 && nr < n && nc >= 0 && nc < n) q.add(nr * n + nc);
                            }
                        }
                    }
                }
            }
            int remSafe = 0, flgMines = 0;
            for (int i = 0; i < 64; i++) {
                if (!mines[i] && !revealed[i]) remSafe++;
                if (mines[i] && flaggedBy[i] != -1) flgMines++;
            }
            if (remSafe == 0 || flgMines == mineCount) {
                if (scores[0] > scores[1]) { winner = 0; ctx.onRoundFinished(0); }
                else if (scores[1] > scores[0]) { winner = 1; ctx.onRoundFinished(1); }
                else { isDraw = true; ctx.onRoundFinished(null); }
            } else {
                turn = 1 - player;
                if (ctx.isBotMode && turn == 1) {
                    botTimer = runLater(450, () -> {
                        List<Integer> closed = new ArrayList<>();
                        for (int i = 0; i < 64; i++) if (!revealed[i] && flaggedBy[i] == -1) closed.add(i);
                        if (closed.isEmpty()) return;
                        int pick = closed.get(new Random().nextInt(closed.size()));
                        applyAction(pick, mines[pick], 1);
                    });
                }
            }
            refreshUI();
        }

        private void refreshUI() {
            for (int i = 0; i < 64; i++) {
                JButton b = cells[i];
                if (flaggedBy[i] == 2) { b.setText("\u2738"); b.setBackground(DesktopCatalog.TERRACOTTA_RED); b.setForeground(DesktopCatalog.WARM_IVORY); }
                else if (flaggedBy[i] != -1) { b.setText("\u2691"); b.setBackground(DesktopCatalog.BRUSHED_BRASS); b.setForeground(DesktopCatalog.ESPRESSO_WALNUT); }
                else if (revealed[i]) {
                    int adj = adjCount(i);
                    b.setText(adj > 0 ? String.valueOf(adj) : "");
                    b.setBackground(new Color(0xE7, 0xDF, 0xD3));
                    b.setForeground(adj >= 3 ? DesktopCatalog.TERRACOTTA_RED : DesktopCatalog.COBALT_SLATE);
                } else {
                    b.setText("");
                    b.setBackground(new Color(0x5D, 0x67, 0x70));
                }
            }
            DesktopGameBridge.updateTurnBanner(banner, bTxt, bExt, turn, ctx.myPlayerIndex, winner, isDraw, ctx.myName, ctx.opponentName, scores[0] + " : " + scores[1]);
        }

        @Override
        public void onIncomingEvent(JsonObj p) {
            String act = p.optString("action", "");
            if ("mines".equals(act)) {
                JsonArr arr = p.getJSONArray("arr");
                for (int i = 0; i < 64; i++) mines[i] = arr.getInt(i) == 1;
                Arrays.fill(revealed, false); Arrays.fill(flaggedBy, -1); scores[0] = 0; scores[1] = 0; turn = 0; winner = null; isDraw = false;
                refreshUI();
            } else if ("act".equals(act)) {
                applyAction(p.getInt("idx"), p.getBoolean("flag"), p.getInt("player"));
            }
        }
        @Override public void onRematch() { if (ctx.isBotMode || ctx.isHost) dealFresh(); }
        @Override public void disposeGame() { if (botTimer != null) botTimer.stop(); }
    }

    // ==========================================
    // 15. DICE DUEL (Zarlar Jangi - 100 ball)
    // ==========================================
    public static final class DiceDuelPanel extends JPanel implements GamePanelContract {
        private final SessionContext ctx;
        private final int target = 100;
        private int[] totals = {0, 0};
        private int turnPot = 0, lastRoll = 6, turn = 0;
        private Integer winner = null;
        private String note = "Zar tashlang yoki ballni saqlang";
        private final JLabel bTxt = new JLabel(), bExt = new JLabel();
        private final JLabel p0Lbl = new JLabel(), p1Lbl = new JLabel(), potLbl = new JLabel(), noteLbl = new JLabel();
        private final JPanel banner, trayCanvas;
        private final JButton rollBtn, bankBtn;
        private Timer botTimer;

        public DiceDuelPanel(SessionContext ctx) {
            super(new BorderLayout(0, 10));
            this.ctx = ctx;
            setOpaque(false);
            banner = DesktopGameBridge.createTurnBanner(bTxt, bExt);
            add(banner, BorderLayout.NORTH);

            JPanel center = new JPanel(new BorderLayout(0, 10));
            center.setOpaque(false);
            JPanel scoreRow = new JPanel(new GridLayout(1, 2, 12, 0));
            scoreRow.setOpaque(false);
            p0Lbl.setHorizontalAlignment(JLabel.CENTER); p0Lbl.setFont(DesktopCatalog.outfit(24f, true));
            p1Lbl.setHorizontalAlignment(JLabel.CENTER); p1Lbl.setFont(DesktopCatalog.outfit(24f, true));
            scoreRow.add(wrapScoreBox(ctx.myName, p0Lbl, DesktopCatalog.EMERALD_LIGHT));
            scoreRow.add(wrapScoreBox(ctx.opponentName, p1Lbl, DesktopCatalog.TOASTED_PARCHMENT));
            center.add(scoreRow, BorderLayout.NORTH);

            trayCanvas = new JPanel(new BorderLayout()) {
                @Override
                protected void paintComponent(Graphics g) {
                    super.paintComponent(g);
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    g2.setColor(DesktopCatalog.FOREST_EMERALD);
                    g2.fill(new RoundRectangle2D.Float(4, 4, getWidth() - 8, getHeight() - 8, 28, 28));
                    g2.setColor(DesktopCatalog.ESPRESSO_WALNUT);
                    g2.setStroke(new BasicStroke(4f));
                    g2.draw(new RoundRectangle2D.Float(4, 4, getWidth() - 8, getHeight() - 8, 28, 28));

                    int s = 110;
                    int dx = (getWidth() - s) / 2, dy = (getHeight() - s) / 2 - 24;
                    g2.setColor(new Color(0, 0, 0, 60));
                    g2.fill(new RoundRectangle2D.Float(dx + 5, dy + 8, s, s, 22, 22));
                    g2.setColor(DesktopCatalog.WARM_IVORY);
                    g2.fill(new RoundRectangle2D.Float(dx, dy, s, s, 22, 22));
                    float[] p = {0.25f, 0.5f, 0.75f};
                    int[][] pips;
                    switch (lastRoll) {
                        case 1: pips = new int[][]{{1, 1}}; break;
                        case 2: pips = new int[][]{{0, 0}, {2, 2}}; break;
                        case 3: pips = new int[][]{{0, 0}, {1, 1}, {2, 2}}; break;
                        case 4: pips = new int[][]{{0, 0}, {2, 0}, {0, 2}, {2, 2}}; break;
                        case 5: pips = new int[][]{{0, 0}, {2, 0}, {1, 1}, {0, 2}, {2, 2}}; break;
                        default: pips = new int[][]{{0, 0}, {2, 0}, {0, 1}, {2, 1}, {0, 2}, {2, 2}}; break;
                    }
                    g2.setColor(lastRoll == 1 ? DesktopCatalog.TERRACOTTA_RED : DesktopCatalog.ESPRESSO_WALNUT);
                    for (int[] pip : pips) {
                        float cx = dx + s * p[pip[0]], cy = dy + s * p[pip[1]], r = s * 0.085f;
                        g2.fill(new Ellipse2D.Float(cx - r, cy - r, r * 2, r * 2));
                    }
                    g2.dispose();
                }
            };
            trayCanvas.setOpaque(false);
            JPanel trayLabels = new JPanel(new GridLayout(2, 1));
            trayLabels.setOpaque(false);
            trayLabels.setBorder(BorderFactory.createEmptyBorder(0, 0, 18, 0));
            potLbl.setHorizontalAlignment(JLabel.CENTER); potLbl.setFont(DesktopCatalog.outfit(22f, true)); potLbl.setForeground(DesktopCatalog.WARM_IVORY);
            noteLbl.setHorizontalAlignment(JLabel.CENTER); noteLbl.setFont(DesktopCatalog.jakarta(14f, false)); noteLbl.setForeground(DesktopCatalog.WARM_IVORY);
            trayLabels.add(potLbl); trayLabels.add(noteLbl);
            trayCanvas.add(trayLabels, BorderLayout.SOUTH);
            center.add(trayCanvas, BorderLayout.CENTER);
            add(center, BorderLayout.CENTER);

            JPanel btns = new JPanel(new GridLayout(1, 2, 12, 0));
            btns.setOpaque(false);
            rollBtn = DesktopGameBridge.createStyledButton("Zar tashlash", DesktopCatalog.FOREST_EMERALD, Color.WHITE);
            bankBtn = DesktopGameBridge.createStyledButton("Saqlash", DesktopCatalog.BRUSHED_BRASS, Color.WHITE);
            rollBtn.addActionListener(e -> {
                int v = new Random().nextInt(6) + 1;
                applyRoll(v, ctx.myPlayerIndex);
                ctx.sendMove(new JsonObj().put("action", "roll").put("val", v).put("player", ctx.myPlayerIndex));
            });
            bankBtn.addActionListener(e -> {
                applyBank(ctx.myPlayerIndex);
                ctx.sendMove(new JsonObj().put("action", "bank").put("player", ctx.myPlayerIndex));
            });
            btns.add(rollBtn); btns.add(bankBtn);
            add(btns, BorderLayout.SOUTH);
            refresh();
        }

        private JPanel wrapScoreBox(String title, JLabel val, Color bg) {
            JPanel p = new JPanel(new BorderLayout());
            p.setBackground(bg);
            p.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));
            JLabel t = new JLabel(title, JLabel.CENTER);
            t.setFont(DesktopCatalog.jakarta(13f, true));
            p.add(t, BorderLayout.NORTH);
            p.add(val, BorderLayout.CENTER);
            return p;
        }

        private void applyRoll(int v, int player) {
            if (winner != null) return;
            lastRoll = v;
            if (v == 1) { turnPot = 0; note = "1 tushdi! Navbat oʻtdi."; turn = 1 - player; }
            else { turnPot += v; note = v + " tushdi! Joriy bank: " + turnPot; }
            refresh();
            maybeBotTurn();
        }

        private void applyBank(int player) {
            if (winner != null || turnPot == 0) return;
            totals[player] += turnPot;
            turnPot = 0;
            if (totals[player] >= target) { winner = player; ctx.onRoundFinished(player); }
            else { note = "Ballar saqlandi!"; turn = 1 - player; }
            refresh();
            maybeBotTurn();
        }

        private void maybeBotTurn() {
            if (!ctx.isBotMode || turn != 1 || winner != null) return;
            botTimer = runLater(550, () -> {
                if (turnPot >= 18 || totals[1] + turnPot >= target) applyBank(1);
                else applyRoll(new Random().nextInt(6) + 1, 1);
            });
        }

        private void refresh() {
            p0Lbl.setText(String.valueOf(totals[ctx.myPlayerIndex]));
            p1Lbl.setText(String.valueOf(totals[1 - ctx.myPlayerIndex]));
            potLbl.setText("Joriy bank: " + turnPot);
            noteLbl.setText(note);
            rollBtn.setEnabled(turn == ctx.myPlayerIndex && winner == null);
            bankBtn.setEnabled(turn == ctx.myPlayerIndex && turnPot > 0 && winner == null);
            bankBtn.setText("Saqlash (+" + turnPot + ")");
            DesktopGameBridge.updateTurnBanner(banner, bTxt, bExt, turn, ctx.myPlayerIndex, winner, false, ctx.myName, ctx.opponentName, "Maqsad: 100");
            trayCanvas.repaint();
        }

        @Override
        public void onIncomingEvent(JsonObj p) {
            if ("roll".equals(p.optString("action", ""))) applyRoll(p.getInt("val"), p.getInt("player"));
            else if ("bank".equals(p.optString("action", ""))) applyBank(p.getInt("player"));
        }
        @Override public void onRematch() { totals[0] = 0; totals[1] = 0; turnPot = 0; lastRoll = 6; turn = 0; winner = null; note = "Zar tashlang yoki ballni saqlang"; refresh(); }
        @Override public void disposeGame() { if (botTimer != null) botTimer.stop(); }
    }
}

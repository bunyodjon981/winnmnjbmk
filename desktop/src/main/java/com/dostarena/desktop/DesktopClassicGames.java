package com.dostarena.desktop;

import com.dostarena.desktop.DesktopGameBridge.GamePanelContract;
import com.dostarena.desktop.DesktopGameBridge.SessionContext;
import com.dostarena.desktop.DesktopJson.JsonObj;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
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

public final class DesktopClassicGames {

    private static Timer runLater(int ms, Runnable r) {
        Timer t = new Timer(ms, e -> r.run());
        t.setRepeats(false);
        t.start();
        return t;
    }

    // ==========================================
    // 1. TIC-TAC-TOE (X va O 3x3 / 5x5)
    // ==========================================
    public static final class TicTacToePanel extends JPanel implements GamePanelContract {
        private final SessionContext ctx;
        private int gridSize = 3;
        private int[] board = new int[9];
        private int turn = 0;
        private Integer winner = null;
        private boolean isDraw = false;
        private List<Integer> winLine = new ArrayList<>();
        private final JLabel bannerText = new JLabel();
        private final JLabel bannerExtra = new JLabel();
        private final JPanel banner;
        private final JPanel canvas;
        private final JButton btn3, btn5;
        private Timer botTimer;

        public TicTacToePanel(SessionContext ctx) {
            super(new BorderLayout(0, 10));
            this.ctx = ctx;
            setOpaque(false);
            Arrays.fill(board, -1);

            JPanel top = new JPanel(new BorderLayout(0, 8));
            top.setOpaque(false);
            JPanel sizeRow = new JPanel(new FlowLayout(FlowLayout.CENTER, 8, 0));
            sizeRow.setOpaque(false);
            btn3 = DesktopGameBridge.createStyledButton("3x3 Klassik", DesktopCatalog.FOREST_EMERALD, Color.WHITE);
            btn5 = DesktopGameBridge.createStyledButton("5x5 (4 ketma-ket)", DesktopCatalog.WARM_LINEN, DesktopCatalog.TEXT_PRIMARY);
            btn3.addActionListener(e -> chooseSize(3));
            btn5.addActionListener(e -> chooseSize(5));
            sizeRow.add(btn3);
            sizeRow.add(btn5);

            banner = DesktopGameBridge.createTurnBanner(bannerText, bannerExtra);
            top.add(sizeRow, BorderLayout.NORTH);
            top.add(banner, BorderLayout.SOUTH);
            add(top, BorderLayout.NORTH);

            canvas = new JPanel() {
                @Override
                protected void paintComponent(Graphics g) {
                    super.paintComponent(g);
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    int s = Math.min(getWidth(), getHeight()) - 20;
                    int ox = (getWidth() - s) / 2;
                    int oy = (getHeight() - s) / 2;
                    g2.setClip(new RoundRectangle2D.Float(ox, oy, s, s, 26, 26));
                    if (DesktopCatalog.BG_WOOD != null) {
                        g2.drawImage(DesktopCatalog.BG_WOOD, ox, oy, s, s, null);
                    } else {
                        g2.setColor(DesktopCatalog.DARK_MAHOGANY);
                        g2.fillRect(ox, oy, s, s);
                    }
                    g2.setClip(null);
                    g2.setColor(DesktopCatalog.ESPRESSO_WALNUT);
                    g2.setStroke(new BasicStroke(3f));
                    g2.draw(new RoundRectangle2D.Float(ox, oy, s, s, 26, 26));

                    float cell = (float) s / gridSize;
                    g2.setColor(new Color(0x2B, 0x1B, 0x12, 160));
                    g2.setStroke(new BasicStroke(4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                    for (int i = 1; i < gridSize; i++) {
                        int p = (int) (ox + cell * i);
                        g2.drawLine(p, oy + 14, p, oy + s - 14);
                        int py = (int) (oy + cell * i);
                        g2.drawLine(ox + 14, py, ox + s - 14, py);
                    }
                    float pad = cell * 0.22f;
                    g2.setStroke(new BasicStroke(8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                    for (int r = 0; r < gridSize; r++) {
                        for (int c = 0; c < gridSize; c++) {
                            int v = board[r * gridSize + c];
                            float cx = ox + c * cell + cell / 2f;
                            float cy = oy + r * cell + cell / 2f;
                            float d = cell / 2f - pad;
                            if (v == 0) {
                                g2.setColor(DesktopCatalog.TERRACOTTA_RED);
                                g2.drawLine((int) (cx - d), (int) (cy - d), (int) (cx + d), (int) (cy + d));
                                g2.drawLine((int) (cx + d), (int) (cy - d), (int) (cx - d), (int) (cy + d));
                            } else if (v == 1) {
                                g2.setColor(DesktopCatalog.WARM_IVORY);
                                g2.draw(new Ellipse2D.Float(cx - d, cy - d, d * 2, d * 2));
                            }
                        }
                    }
                    if (winLine.size() >= 2) {
                        int f = winLine.get(0);
                        int l = winLine.get(winLine.size() - 1);
                        g2.setColor(DesktopCatalog.BRUSHED_BRASS);
                        g2.setStroke(new BasicStroke(7f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                        g2.drawLine(
                            (int) (ox + (f % gridSize) * cell + cell / 2f),
                            (int) (oy + (f / gridSize) * cell + cell / 2f),
                            (int) (ox + (l % gridSize) * cell + cell / 2f),
                            (int) (oy + (l / gridSize) * cell + cell / 2f)
                        );
                    }
                    g2.dispose();
                }
            };
            canvas.setOpaque(false);
            canvas.addMouseListener(new MouseAdapter() {
                @Override
                public void mousePressed(MouseEvent e) {
                    if (turn != ctx.myPlayerIndex || winner != null || isDraw) return;
                    int s = Math.min(canvas.getWidth(), canvas.getHeight()) - 20;
                    int ox = (canvas.getWidth() - s) / 2;
                    int oy = (canvas.getHeight() - s) / 2;
                    if (e.getX() < ox || e.getX() >= ox + s || e.getY() < oy || e.getY() >= oy + s) return;
                    float cell = (float) s / gridSize;
                    int c = Math.min(gridSize - 1, (int) ((e.getX() - ox) / cell));
                    int r = Math.min(gridSize - 1, (int) ((e.getY() - oy) / cell));
                    int idx = r * gridSize + c;
                    if (board[idx] == -1) {
                        applyMove(idx, ctx.myPlayerIndex);
                        ctx.sendMove(new JsonObj().put("action", "move").put("idx", idx).put("player", ctx.myPlayerIndex));
                    }
                }
            });
            add(canvas, BorderLayout.CENTER);
            refreshBanner();
        }

        private void chooseSize(int sz) {
            if (!ctx.isBotMode && !ctx.isHost) return;
            resetSize(sz);
            ctx.sendMove(new JsonObj().put("action", "size").put("n", sz));
        }

        private void resetSize(int sz) {
            gridSize = sz;
            board = new int[sz * sz];
            Arrays.fill(board, -1);
            turn = 0;
            winner = null;
            isDraw = false;
            winLine.clear();
            btn3.setBackground(sz == 3 ? DesktopCatalog.FOREST_EMERALD : DesktopCatalog.WARM_LINEN);
            btn3.setForeground(sz == 3 ? Color.WHITE : DesktopCatalog.TEXT_PRIMARY);
            btn5.setBackground(sz == 5 ? DesktopCatalog.FOREST_EMERALD : DesktopCatalog.WARM_LINEN);
            btn5.setForeground(sz == 5 ? Color.WHITE : DesktopCatalog.TEXT_PRIMARY);
            refreshBanner();
            canvas.repaint();
        }

        private void applyMove(int idx, int player) {
            if (board[idx] != -1 || winner != null || isDraw) return;
            board[idx] = player;
            List<Integer> line = new ArrayList<>();
            Integer w = checkWin(board, gridSize, line);
            if (w != null) {
                winner = w;
                winLine = line;
                ctx.onRoundFinished(w);
            } else if (isFull(board)) {
                isDraw = true;
                ctx.onRoundFinished(null);
            } else {
                turn = 1 - player;
                maybeBotMove();
            }
            refreshBanner();
            canvas.repaint();
        }

        private void maybeBotMove() {
            if (!ctx.isBotMode || turn != 1 || winner != null || isDraw) return;
            botTimer = runLater(380, () -> {
                List<Integer> empty = new ArrayList<>();
                for (int i = 0; i < board.length; i++) if (board[i] == -1) empty.add(i);
                if (empty.isEmpty()) return;
                int chosen;
                if (gridSize == 3) {
                    chosen = bestMove3(board, 1);
                } else {
                    chosen = -1;
                    for (int idx : empty) {
                        int[] c = board.clone(); c[idx] = 1;
                        if (Integer.valueOf(1).equals(checkWin(c, gridSize, new ArrayList<>()))) { chosen = idx; break; }
                    }
                    if (chosen == -1) {
                        for (int idx : empty) {
                            int[] c = board.clone(); c[idx] = 0;
                            if (Integer.valueOf(0).equals(checkWin(c, gridSize, new ArrayList<>()))) { chosen = idx; break; }
                        }
                    }
                    if (chosen == -1) chosen = empty.get(new Random().nextInt(empty.size()));
                }
                applyMove(chosen, 1);
            });
        }

        private static Integer checkWin(int[] b, int n, List<Integer> outLine) {
            int target = n == 3 ? 3 : 4;
            int[][] dirs = {{1, 0}, {0, 1}, {1, 1}, {1, -1}};
            for (int r = 0; r < n; r++) {
                for (int c = 0; c < n; c++) {
                    int p = b[r * n + c];
                    if (p == -1) continue;
                    for (int[] d : dirs) {
                        List<Integer> cells = new ArrayList<>();
                        cells.add(r * n + c);
                        boolean ok = true;
                        for (int k = 1; k < target; k++) {
                            int nr = r + d[1] * k, nc = c + d[0] * k;
                            if (nr < 0 || nr >= n || nc < 0 || nc >= n || b[nr * n + nc] != p) { ok = false; break; }
                            cells.add(nr * n + nc);
                        }
                        if (ok) { outLine.addAll(cells); return p; }
                    }
                }
            }
            return null;
        }

        private static boolean isFull(int[] b) {
            for (int v : b) if (v == -1) return false;
            return true;
        }

        private static int bestMove3(int[] b, int ai) {
            int bestScore = -1000, bestIdx = 0;
            for (int i = 0; i < 9; i++) {
                if (b[i] == -1) {
                    int[] c = b.clone(); c[i] = ai;
                    int s = minimax(c, false, 0, ai);
                    if (s > bestScore) { bestScore = s; bestIdx = i; }
                }
            }
            return bestIdx;
        }

        private static int minimax(int[] b, boolean max, int depth, int ai) {
            Integer w = checkWin(b, 3, new ArrayList<>());
            if (w != null) return w == ai ? (10 - depth) : (depth - 10);
            if (isFull(b)) return 0;
            int best = max ? -100 : 100;
            for (int i = 0; i < 9; i++) {
                if (b[i] == -1) {
                    b[i] = max ? ai : (1 - ai);
                    int s = minimax(b, !max, depth + 1, ai);
                    b[i] = -1;
                    best = max ? Math.max(best, s) : Math.min(best, s);
                }
            }
            return best;
        }

        private void refreshBanner() {
            DesktopGameBridge.updateTurnBanner(banner, bannerText, bannerExtra, turn, ctx.myPlayerIndex, winner, isDraw, ctx.myName, ctx.opponentName, "");
        }

        @Override
        public void onIncomingEvent(JsonObj payload) {
            String act = payload.optString("action", "");
            if ("move".equals(act)) applyMove(payload.getInt("idx"), payload.getInt("player"));
            else if ("size".equals(act)) resetSize(payload.getInt("n"));
        }

        @Override public void onRematch() { resetSize(gridSize); }
        @Override public void disposeGame() { if (botTimer != null) botTimer.stop(); }
    }

    // ==========================================
    // 2. CONNECT FOUR (Toʻrtta Ketma-Ket 7x6)
    // ==========================================
    public static final class ConnectFourPanel extends JPanel implements GamePanelContract {
        private final SessionContext ctx;
        private final int rows = 6, cols = 7;
        private int[] board = new int[42];
        private int turn = 0;
        private Integer winner = null;
        private boolean isDraw = false;
        private final JLabel bTxt = new JLabel(), bExt = new JLabel();
        private final JPanel banner, canvas;
        private Timer botTimer;

        public ConnectFourPanel(SessionContext ctx) {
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
                    float w = getWidth() - 24, h = getHeight() - 24;
                    float scale = Math.min(w / 7f, h / 6f);
                    float bw = scale * 7f, bh = scale * 6f;
                    float ox = (getWidth() - bw) / 2f, oy = (getHeight() - bh) / 2f;
                    g2.setColor(new Color(0x3E, 0x29, 0x1C));
                    g2.fill(new RoundRectangle2D.Float(ox, oy, bw, bh, 24, 24));
                    g2.setColor(new Color(0x28, 0x19, 0x10));
                    g2.setStroke(new BasicStroke(3f));
                    g2.draw(new RoundRectangle2D.Float(ox, oy, bw, bh, 24, 24));

                    float rad = scale * 0.38f;
                    for (int r = 0; r < rows; r++) {
                        for (int c = 0; c < cols; c++) {
                            float cx = ox + c * scale + scale / 2f;
                            float cy = oy + r * scale + scale / 2f;
                            int v = board[r * cols + c];
                            Color col = v == 0 ? DesktopCatalog.TERRACOTTA_RED : v == 1 ? DesktopCatalog.BRUSHED_BRASS : new Color(0x21, 0x14, 0x0D);
                            g2.setColor(col);
                            g2.fill(new Ellipse2D.Float(cx - rad, cy - rad, rad * 2, rad * 2));
                            if (v != -1) {
                                g2.setColor(new Color(255, 255, 255, 65));
                                g2.fill(new Ellipse2D.Float(cx - rad * 0.55f, cy - rad * 0.55f, rad * 0.7f, rad * 0.7f));
                            }
                        }
                    }
                    g2.dispose();
                }
            };
            canvas.setOpaque(false);
            canvas.addMouseListener(new MouseAdapter() {
                @Override
                public void mousePressed(MouseEvent e) {
                    if (turn != ctx.myPlayerIndex || winner != null || isDraw) return;
                    float w = canvas.getWidth() - 24, h = canvas.getHeight() - 24;
                    float scale = Math.min(w / 7f, h / 6f);
                    float bw = scale * 7f, ox = (canvas.getWidth() - bw) / 2f;
                    int col = Math.max(0, Math.min(cols - 1, (int) ((e.getX() - ox) / scale)));
                    if (dropRow(board, col) >= 0) {
                        applyDrop(col, ctx.myPlayerIndex);
                        ctx.sendMove(new JsonObj().put("col", col).put("player", ctx.myPlayerIndex));
                    }
                }
            });
            add(canvas, BorderLayout.CENTER);
            refresh();
        }

        private int dropRow(int[] b, int col) {
            for (int r = rows - 1; r >= 0; r--) if (b[r * cols + col] == -1) return r;
            return -1;
        }

        private Integer checkWin(int[] b) {
            int[][] dirs = {{1, 0}, {0, 1}, {1, 1}, {1, -1}};
            for (int r = 0; r < rows; r++) for (int c = 0; c < cols; c++) {
                int p = b[r * cols + c];
                if (p == -1) continue;
                for (int[] d : dirs) {
                    boolean ok = true;
                    for (int k = 1; k <= 3; k++) {
                        int nr = r + d[1] * k, nc = c + d[0] * k;
                        if (nr < 0 || nr >= rows || nc < 0 || nc >= cols || b[nr * cols + nc] != p) { ok = false; break; }
                    }
                    if (ok) return p;
                }
            }
            return null;
        }

        private void applyDrop(int col, int player) {
            if (winner != null || isDraw) return;
            int r = dropRow(board, col);
            if (r < 0) return;
            board[r * cols + col] = player;
            Integer w = checkWin(board);
            if (w != null) { winner = w; ctx.onRoundFinished(w); }
            else {
                boolean full = true;
                for (int v : board) if (v == -1) { full = false; break; }
                if (full) { isDraw = true; ctx.onRoundFinished(null); }
                else {
                    turn = 1 - player;
                    if (ctx.isBotMode && turn == 1) {
                        botTimer = runLater(420, () -> {
                            List<Integer> valid = new ArrayList<>();
                            for (int c = 0; c < cols; c++) if (dropRow(board, c) >= 0) valid.add(c);
                            if (valid.isEmpty()) return;
                            int chosen = -1;
                            for (int c : valid) {
                                int[] cp = board.clone(); cp[dropRow(cp, c) * cols + c] = 1;
                                if (Integer.valueOf(1).equals(checkWin(cp))) { chosen = c; break; }
                            }
                            if (chosen == -1) {
                                for (int c : valid) {
                                    int[] cp = board.clone(); cp[dropRow(cp, c) * cols + c] = 0;
                                    if (Integer.valueOf(0).equals(checkWin(cp))) { chosen = c; break; }
                                }
                            }
                            if (chosen == -1) chosen = valid.stream().min((a, b2) -> Integer.compare(Math.abs(a - 3), Math.abs(b2 - 3))).get();
                            applyDrop(chosen, 1);
                        });
                    }
                }
            }
            refresh();
            canvas.repaint();
        }

        private void refresh() {
            DesktopGameBridge.updateTurnBanner(banner, bTxt, bExt, turn, ctx.myPlayerIndex, winner, isDraw, ctx.myName, ctx.opponentName, "");
        }

        @Override public void onIncomingEvent(JsonObj p) { applyDrop(p.getInt("col"), p.getInt("player")); }
        @Override public void onRematch() { Arrays.fill(board, -1); turn = 0; winner = null; isDraw = false; refresh(); canvas.repaint(); }
        @Override public void disposeGame() { if (botTimer != null) botTimer.stop(); }
    }

    // ==========================================
    // 3. CHECKERS (Shashka 8x8)
    // ==========================================
    public static final class CheckersPanel extends JPanel implements GamePanelContract {
        private final SessionContext ctx;
        private int[] board = new int[64];
        private int turn = 0;
        private Integer selected = null;
        private Integer winner = null;
        private final JLabel bTxt = new JLabel(), bExt = new JLabel();
        private final JPanel banner, canvas;
        private Timer botTimer;

        private static final class Move {
            final int from, to;
            final Integer cap;
            Move(int f, int t, Integer c) { from = f; to = t; cap = c; }
        }

        public CheckersPanel(SessionContext ctx) {
            super(new BorderLayout(0, 10));
            this.ctx = ctx;
            setOpaque(false);
            initBoard();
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
                    float cell = s / 8f;
                    List<Move> all = legalMoves(board, turn);
                    for (int r = 0; r < 8; r++) {
                        for (int c = 0; c < 8; c++) {
                            int idx = r * 8 + c;
                            boolean dark = (r + c) % 2 == 1;
                            g2.setColor(dark ? new Color(0x4A, 0x31, 0x22) : new Color(0xEB, 0xDC, 0xCB));
                            g2.fillRect((int) (ox + c * cell), (int) (oy + r * cell), (int) Math.ceil(cell), (int) Math.ceil(cell));
                            if (selected != null && selected == idx) {
                                g2.setColor(new Color(0xB5, 0x80, 0x2B, 115));
                                g2.fillRect((int) (ox + c * cell), (int) (oy + r * cell), (int) Math.ceil(cell), (int) Math.ceil(cell));
                            }
                            if (selected != null) {
                                for (Move m : all) {
                                    if (m.from == selected && m.to == idx) {
                                        g2.setColor(new Color(0x1F, 0x6B, 0x4E, 180));
                                        float dr = cell * 0.16f;
                                        g2.fill(new Ellipse2D.Float(ox + c * cell + cell / 2 - dr, oy + r * cell + cell / 2 - dr, dr * 2, dr * 2));
                                    }
                                }
                            }
                            int p = board[idx];
                            if (p != 0) {
                                float cx = ox + c * cell + cell / 2f, cy = oy + r * cell + cell / 2f, rad = cell * 0.36f;
                                boolean isP0 = ownerOf(p) == 0;
                                DesktopArtwork.drawShadedDisc(g2, cx, cy, rad,
                                    isP0 ? new Color(0xFA, 0xF3, 0xE6) : new Color(0xC7, 0x4A, 0x36),
                                    isP0 ? new Color(0xCB, 0xBB, 0xA4) : new Color(0x7B, 0x22, 0x16));
                                if (p == 2 || p == 4) {
                                    g2.setColor(DesktopCatalog.BRUSHED_BRASS);
                                    g2.fill(new Ellipse2D.Float(cx - rad * 0.32f, cy - rad * 0.32f, rad * 0.64f, rad * 0.64f));
                                }
                            }
                        }
                    }
                    g2.setColor(DesktopCatalog.ESPRESSO_WALNUT);
                    g2.setStroke(new BasicStroke(3f));
                    g2.drawRect(ox, oy, s, s);
                    g2.dispose();
                }
            };
            canvas.setOpaque(false);
            canvas.addMouseListener(new MouseAdapter() {
                @Override
                public void mousePressed(MouseEvent e) {
                    if (turn != ctx.myPlayerIndex || winner != null) return;
                    int s = Math.min(canvas.getWidth(), canvas.getHeight()) - 20;
                    int ox = (canvas.getWidth() - s) / 2, oy = (canvas.getHeight() - s) / 2;
                    if (e.getX() < ox || e.getX() >= ox + s || e.getY() < oy || e.getY() >= oy + s) return;
                    float cell = s / 8f;
                    int c = Math.min(7, (int) ((e.getX() - ox) / cell));
                    int r = Math.min(7, (int) ((e.getY() - oy) / cell));
                    int idx = r * 8 + c;
                    List<Move> all = legalMoves(board, turn);
                    Move match = null;
                    if (selected != null) {
                        for (Move m : all) if (m.from == selected && m.to == idx) { match = m; break; }
                    }
                    if (match != null) {
                        applyMove(match, ctx.myPlayerIndex);
                        JsonObj json = new JsonObj().put("from", match.from).put("to", match.to).put("player", ctx.myPlayerIndex);
                        if (match.cap != null) json.put("cap", match.cap);
                        ctx.sendMove(json);
                    } else if (ownerOf(board[idx]) == ctx.myPlayerIndex && all.stream().anyMatch(m -> m.from == idx)) {
                        selected = idx;
                        canvas.repaint();
                    } else {
                        selected = null;
                        canvas.repaint();
                    }
                }
            });
            add(canvas, BorderLayout.CENTER);
            refresh();
        }

        private void initBoard() {
            Arrays.fill(board, 0);
            for (int r = 0; r <= 2; r++) for (int c = 0; c < 8; c++) if ((r + c) % 2 == 1) board[r * 8 + c] = 3;
            for (int r = 5; r <= 7; r++) for (int c = 0; c < 8; c++) if ((r + c) % 2 == 1) board[r * 8 + c] = 1;
        }

        private static int ownerOf(int p) { return (p == 1 || p == 2) ? 0 : (p == 3 || p == 4) ? 1 : -1; }

        private List<Move> legalMoves(int[] b, int player) {
            List<Move> jumps = new ArrayList<>(), steps = new ArrayList<>();
            for (int idx = 0; idx < 64; idx++) {
                int p = b[idx];
                if (ownerOf(p) != player) continue;
                boolean isKing = p == 2 || p == 4;
                int r = idx / 8, c = idx % 8;
                int[] drs = isKing ? new int[]{-1, 1} : (player == 0 ? new int[]{-1} : new int[]{1});
                for (int dr : drs) for (int dc : new int[]{-1, 1}) {
                    int nr = r + dr, nc = c + dc;
                    if (nr >= 0 && nr < 8 && nc >= 0 && nc < 8) {
                        int ni = nr * 8 + nc;
                        if (b[ni] == 0) steps.add(new Move(idx, ni, null));
                        else if (ownerOf(b[ni]) == 1 - player) {
                            int jr = nr + dr, jc = nc + dc;
                            if (jr >= 0 && jr < 8 && jc >= 0 && jc < 8 && b[jr * 8 + jc] == 0) {
                                jumps.add(new Move(idx, jr * 8 + jc, ni));
                            }
                        }
                    }
                }
            }
            return jumps.isEmpty() ? steps : jumps;
        }

        private void applyMove(Move m, int player) {
            int piece = board[m.from];
            board[m.from] = 0;
            if (m.cap != null) board[m.cap] = 0;
            int destR = m.to / 8;
            if (piece == 1 && destR == 0) piece = 2;
            if (piece == 3 && destR == 7) piece = 4;
            board[m.to] = piece;
            selected = null;
            int opp = 1 - player;
            List<Move> oppMoves = legalMoves(board, opp);
            boolean oppHas = false;
            for (int v : board) if (ownerOf(v) == opp) { oppHas = true; break; }
            if (!oppHas || oppMoves.isEmpty()) {
                winner = player;
                ctx.onRoundFinished(player);
            } else {
                turn = opp;
                if (ctx.isBotMode && turn == 1) {
                    botTimer = runLater(450, () -> {
                        List<Move> ms = legalMoves(board, 1);
                        if (ms.isEmpty()) return;
                        Move ch = ms.stream().filter(x -> x.cap != null).findFirst()
                            .orElse(ms.stream().filter(x -> x.to / 8 == 7).findFirst()
                            .orElse(ms.get(new Random().nextInt(ms.size()))));
                        applyMove(ch, 1);
                    });
                }
            }
            refresh();
            canvas.repaint();
        }

        private void refresh() {
            DesktopGameBridge.updateTurnBanner(banner, bTxt, bExt, turn, ctx.myPlayerIndex, winner, false, ctx.myName, ctx.opponentName, "");
        }

        @Override public void onIncomingEvent(JsonObj p) {
            Integer cap = p.has("cap") ? p.getInt("cap") : null;
            applyMove(new Move(p.getInt("from"), p.getInt("to"), cap), p.getInt("player"));
        }
        @Override public void onRematch() { initBoard(); turn = 0; selected = null; winner = null; refresh(); canvas.repaint(); }
        @Override public void disposeGame() { if (botTimer != null) botTimer.stop(); }
    }

    // ==========================================
    // 4. CHESS (Shaxmat 8x8)
    // ==========================================
    public static final class ChessPanel extends JPanel implements GamePanelContract {
        private final SessionContext ctx;
        private int[] board;
        private int turn = 0;
        private Integer selected = null;
        private Integer winner = null;
        private boolean isDraw = false;
        private final JLabel bTxt = new JLabel(), bExt = new JLabel();
        private final JPanel banner, canvas;
        private Timer botTimer;

        public ChessPanel(SessionContext ctx) {
            super(new BorderLayout(0, 10));
            this.ctx = ctx;
            setOpaque(false);
            board = initChess();
            banner = DesktopGameBridge.createTurnBanner(bTxt, bExt);
            add(banner, BorderLayout.NORTH);

            canvas = new JPanel() {
                @Override
                protected void paintComponent(Graphics g) {
                    super.paintComponent(g);
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                    int s = Math.min(getWidth(), getHeight()) - 20;
                    int ox = (getWidth() - s) / 2, oy = (getHeight() - s) / 2;
                    float cell = s / 8f;
                    List<int[]> legal = legalMoves(board, turn);

                    for (int r = 0; r < 8; r++) for (int c = 0; c < 8; c++) {
                        int idx = r * 8 + c;
                        boolean dark = (r + c) % 2 == 1;
                        Color bg = (selected != null && selected == idx) ? new Color(0xB5, 0x80, 0x2B, 170)
                            : dark ? new Color(0x7B, 0x53, 0x38) : new Color(0xF0, 0xDF, 0xC8);
                        g2.setColor(bg);
                        g2.fillRect((int) (ox + c * cell), (int) (oy + r * cell), (int) Math.ceil(cell), (int) Math.ceil(cell));
                        boolean isTarget = selected != null && legal.stream().anyMatch(m -> m[0] == selected && m[1] == idx);
                        if (isTarget) {
                            if (board[idx] == 0) {
                                g2.setColor(new Color(0x1F, 0x6B, 0x4E, 180));
                                float dr = cell * 0.14f;
                                g2.fill(new Ellipse2D.Float(ox + c * cell + cell / 2 - dr, oy + r * cell + cell / 2 - dr, dr * 2, dr * 2));
                            } else {
                                g2.setColor(DesktopCatalog.TERRACOTTA_RED);
                                g2.setStroke(new BasicStroke(3f));
                                g2.drawRect((int) (ox + c * cell + 3), (int) (oy + r * cell + 3), (int) (cell - 6), (int) (cell - 6));
                            }
                        }
                        if (board[idx] != 0) {
                            String sym = symbolFor(board[idx]);
                            g2.setFont(new Font("SansSerif", Font.PLAIN, (int) (cell * 0.62f)));
                            FontMetrics fm = g2.getFontMetrics();
                            int tx = (int) (ox + c * cell + (cell - fm.stringWidth(sym)) / 2f);
                            int ty = (int) (oy + r * cell + (cell + fm.getAscent() - fm.getDescent()) / 2f);
                            g2.setColor(board[idx] > 0 ? new Color(0xFF, 0xFB, 0xF2) : new Color(0x1E, 0x14, 0x0E));
                            g2.drawString(sym, tx, ty);
                        }
                    }
                    g2.setColor(DesktopCatalog.ESPRESSO_WALNUT);
                    g2.setStroke(new BasicStroke(3f));
                    g2.drawRect(ox, oy, s, s);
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
                    float cell = s / 8f;
                    int c = Math.min(7, (int) ((e.getX() - ox) / cell));
                    int r = Math.min(7, (int) ((e.getY() - oy) / cell));
                    int idx = r * 8 + c;
                    List<int[]> legal = legalMoves(board, turn);
                    if (selected != null && legal.stream().anyMatch(m -> m[0] == selected && m[1] == idx)) {
                        int from = selected;
                        applyChess(from, idx, ctx.myPlayerIndex);
                        ctx.sendMove(new JsonObj().put("from", from).put("to", idx).put("player", ctx.myPlayerIndex));
                    } else if (pieceOwner(board[idx]) == ctx.myPlayerIndex) {
                        selected = idx;
                        canvas.repaint();
                    } else {
                        selected = null;
                        canvas.repaint();
                    }
                }
            });
            add(canvas, BorderLayout.CENTER);
            refresh();
        }

        private static int[] initChess() {
            return new int[]{
                -4, -2, -3, -5, -6, -3, -2, -4,
                -1, -1, -1, -1, -1, -1, -1, -1,
                0, 0, 0, 0, 0, 0, 0, 0,
                0, 0, 0, 0, 0, 0, 0, 0,
                0, 0, 0, 0, 0, 0, 0, 0,
                0, 0, 0, 0, 0, 0, 0, 0,
                1, 1, 1, 1, 1, 1, 1, 1,
                4, 2, 3, 5, 6, 3, 2, 4
            };
        }

        private static int pieceOwner(int p) { return p > 0 ? 0 : p < 0 ? 1 : -1; }

        private static String symbolFor(int p) {
            switch (p) {
                case 1: return "\u2659"; case 2: return "\u2658"; case 3: return "\u2657";
                case 4: return "\u2656"; case 5: return "\u2655"; case 6: return "\u2654";
                case -1: return "\u265F"; case -2: return "\u265E"; case -3: return "\u265D";
                case -4: return "\u265C"; case -5: return "\u265B"; case -6: return "\u265A";
                default: return "";
            }
        }

        private static List<Integer> rawMoves(int[] b, int idx) {
            int p = b[idx];
            List<Integer> res = new ArrayList<>();
            if (p == 0) return res;
            int owner = pieceOwner(p), r = idx / 8, c = idx % 8;
            int[][] diag = {{-1, -1}, {-1, 1}, {1, -1}, {1, 1}};
            int[][] orth = {{-1, 0}, {1, 0}, {0, -1}, {0, 1}};
            switch (Math.abs(p)) {
                case 1: {
                    int dir = owner == 0 ? -1 : 1, start = owner == 0 ? 6 : 1, nr = r + dir;
                    if (nr >= 0 && nr < 8) {
                        if (b[nr * 8 + c] == 0) {
                            res.add(nr * 8 + c);
                            int nr2 = r + dir * 2;
                            if (r == start && b[nr2 * 8 + c] == 0) res.add(nr2 * 8 + c);
                        }
                        for (int dc : new int[]{-1, 1}) {
                            int nc = c + dc;
                            if (nc >= 0 && nc < 8 && pieceOwner(b[nr * 8 + nc]) == 1 - owner) res.add(nr * 8 + nc);
                        }
                    }
                    break;
                }
                case 2: {
                    int[][] j = {{-2, -1}, {-2, 1}, {-1, -2}, {-1, 2}, {1, -2}, {1, 2}, {2, -1}, {2, 1}};
                    for (int[] d : j) {
                        int nr = r + d[0], nc = c + d[1];
                        if (nr >= 0 && nr < 8 && nc >= 0 && nc < 8 && pieceOwner(b[nr * 8 + nc]) != owner) res.add(nr * 8 + nc);
                    }
                    break;
                }
                case 3: slide(b, r, c, owner, diag, res); break;
                case 4: slide(b, r, c, owner, orth, res); break;
                case 5: slide(b, r, c, owner, diag, res); slide(b, r, c, owner, orth, res); break;
                case 6: {
                    for (int dr = -1; dr <= 1; dr++) for (int dc = -1; dc <= 1; dc++) {
                        if (dr == 0 && dc == 0) continue;
                        int nr = r + dr, nc = c + dc;
                        if (nr >= 0 && nr < 8 && nc >= 0 && nc < 8 && pieceOwner(b[nr * 8 + nc]) != owner) res.add(nr * 8 + nc);
                    }
                    break;
                }
            }
            return res;
        }

        private static void slide(int[] b, int r, int c, int owner, int[][] dirs, List<Integer> res) {
            for (int[] d : dirs) {
                int nr = r + d[0], nc = c + d[1];
                while (nr >= 0 && nr < 8 && nc >= 0 && nc < 8) {
                    int ni = nr * 8 + nc;
                    if (b[ni] == 0) res.add(ni);
                    else { if (pieceOwner(b[ni]) != owner) res.add(ni); break; }
                    nr += d[0]; nc += d[1];
                }
            }
        }

        private static boolean isInCheck(int[] b, int player) {
            int king = player == 0 ? 6 : -6, kIdx = -1;
            for (int i = 0; i < 64; i++) if (b[i] == king) { kIdx = i; break; }
            if (kIdx < 0) return true;
            for (int i = 0; i < 64; i++) {
                if (pieceOwner(b[i]) == 1 - player && rawMoves(b, i).contains(kIdx)) return true;
            }
            return false;
        }

        private static List<int[]> legalMoves(int[] b, int player) {
            List<int[]> list = new ArrayList<>();
            for (int i = 0; i < 64; i++) {
                if (pieceOwner(b[i]) != player) continue;
                for (int to : rawMoves(b, i)) {
                    int[] cp = b.clone(); cp[to] = cp[i]; cp[i] = 0;
                    if (!isInCheck(cp, player)) list.add(new int[]{i, to});
                }
            }
            return list;
        }

        private static int pieceVal(int p) {
            switch (Math.abs(p)) { case 1: return 10; case 2: return 30; case 3: return 32; case 4: return 50; case 5: return 90; case 6: return 900; default: return 0; }
        }

        private void applyChess(int from, int to, int player) {
            int p = board[from];
            board[from] = 0;
            if (p == 1 && to / 8 == 0) p = 5;
            if (p == -1 && to / 8 == 7) p = -5;
            board[to] = p;
            selected = null;
            int opp = 1 - player;
            List<int[]> oppMoves = legalMoves(board, opp);
            if (oppMoves.isEmpty()) {
                if (isInCheck(board, opp)) { winner = player; ctx.onRoundFinished(player); }
                else { isDraw = true; ctx.onRoundFinished(null); }
            } else {
                turn = opp;
                if (ctx.isBotMode && turn == 1) {
                    botTimer = runLater(450, () -> {
                        List<int[]> ms = legalMoves(board, 1);
                        if (ms.isEmpty()) return;
                        int bestScore = Integer.MIN_VALUE;
                        List<int[]> bestList = new ArrayList<>();
                        for (int[] m : ms) {
                            int[] cp = board.clone();
                            int sc = pieceVal(cp[m[1]]);
                            cp[m[1]] = cp[m[0]]; cp[m[0]] = 0;
                            if (isInCheck(cp, 0)) sc += 8;
                            if ((m[1] / 8) >= 2 && (m[1] / 8) <= 5 && (m[1] % 8) >= 2 && (m[1] % 8) <= 5) sc += 3;
                            if (sc > bestScore) { bestScore = sc; bestList.clear(); bestList.add(m); }
                            else if (sc == bestScore) bestList.add(m);
                        }
                        int[] ch = bestList.get(new Random().nextInt(bestList.size()));
                        applyChess(ch[0], ch[1], 1);
                    });
                }
            }
            refresh();
            canvas.repaint();
        }

        private void refresh() {
            String note = (winner == null && isInCheck(board, turn)) ? "SHOH!" : "";
            DesktopGameBridge.updateTurnBanner(banner, bTxt, bExt, turn, ctx.myPlayerIndex, winner, isDraw, ctx.myName, ctx.opponentName, note);
        }

        @Override public void onIncomingEvent(JsonObj p) { applyChess(p.getInt("from"), p.getInt("to"), p.getInt("player")); }
        @Override public void onRematch() { board = initChess(); turn = 0; selected = null; winner = null; isDraw = false; refresh(); canvas.repaint(); }
        @Override public void disposeGame() { if (botTimer != null) botTimer.stop(); }
    }

    // ==========================================
    // 5. REVERSI (Othello 8x8)
    // ==========================================
    public static final class ReversiPanel extends JPanel implements GamePanelContract {
        private final SessionContext ctx;
        private int[] board = initReversi();
        private int turn = 0;
        private Integer winner = null;
        private boolean isDraw = false;
        private final JLabel bTxt = new JLabel(), bExt = new JLabel();
        private final JPanel banner, canvas;
        private Timer botTimer;

        public ReversiPanel(SessionContext ctx) {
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
                    int s = Math.min(getWidth(), getHeight()) - 20;
                    int ox = (getWidth() - s) / 2, oy = (getHeight() - s) / 2;
                    g2.setClip(new RoundRectangle2D.Float(ox, oy, s, s, 20, 20));
                    if (DesktopCatalog.BG_FELT != null) g2.drawImage(DesktopCatalog.BG_FELT, ox, oy, s, s, null);
                    else { g2.setColor(DesktopCatalog.FOREST_EMERALD); g2.fillRect(ox, oy, s, s); }
                    g2.setClip(null);
                    float cell = s / 8f;
                    g2.setColor(new Color(0, 0, 0, 90));
                    for (int i = 1; i < 8; i++) {
                        g2.drawLine((int) (ox + cell * i), oy, (int) (ox + cell * i), oy + s);
                        g2.drawLine(ox, (int) (oy + cell * i), ox + s, (int) (oy + cell * i));
                    }
                    List<Integer> myValid = (turn == ctx.myPlayerIndex) ? validMoves(board, ctx.myPlayerIndex) : new ArrayList<>();
                    for (int idx = 0; idx < 64; idx++) {
                        int r = idx / 8, c = idx % 8;
                        float cx = ox + c * cell + cell / 2f, cy = oy + r * cell + cell / 2f;
                        int v = board[idx];
                        if (v == 0 || v == 1) {
                            DesktopArtwork.drawShadedDisc(g2, cx, cy, cell * 0.37f,
                                v == 0 ? new Color(0x42, 0x3A, 0x36) : new Color(0xFF, 0xFC, 0xF5),
                                v == 0 ? new Color(0x17, 0x12, 0x10) : new Color(0xD5, 0xC8, 0xB5));
                        } else if (myValid.contains(idx)) {
                            g2.setColor(new Color(0xB5, 0x80, 0x2B, 185));
                            float dr = cell * 0.12f;
                            g2.fill(new Ellipse2D.Float(cx - dr, cy - dr, dr * 2, dr * 2));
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
                    float cell = s / 8f;
                    int idx = Math.min(7, (int) ((e.getY() - oy) / cell)) * 8 + Math.min(7, (int) ((e.getX() - ox) / cell));
                    if (!flipsForMove(board, idx, ctx.myPlayerIndex).isEmpty()) {
                        applyReversi(idx, ctx.myPlayerIndex);
                        ctx.sendMove(new JsonObj().put("idx", idx).put("player", ctx.myPlayerIndex));
                    }
                }
            });
            add(canvas, BorderLayout.CENTER);
            refresh();
        }

        private static int[] initReversi() {
            int[] b = new int[64];
            Arrays.fill(b, -1);
            b[3 * 8 + 3] = 1; b[3 * 8 + 4] = 0;
            b[4 * 8 + 3] = 0; b[4 * 8 + 4] = 1;
            return b;
        }

        private static List<Integer> flipsForMove(int[] b, int idx, int player) {
            List<Integer> flipped = new ArrayList<>();
            if (b[idx] != -1) return flipped;
            int r = idx / 8, c = idx % 8;
            for (int dr = -1; dr <= 1; dr++) for (int dc = -1; dc <= 1; dc++) {
                if (dr == 0 && dc == 0) continue;
                List<Integer> tmp = new ArrayList<>();
                int nr = r + dr, nc = c + dc;
                while (nr >= 0 && nr < 8 && nc >= 0 && nc < 8 && b[nr * 8 + nc] == 1 - player) {
                    tmp.add(nr * 8 + nc); nr += dr; nc += dc;
                }
                if (!tmp.isEmpty() && nr >= 0 && nr < 8 && nc >= 0 && nc < 8 && b[nr * 8 + nc] == player) {
                    flipped.addAll(tmp);
                }
            }
            return flipped;
        }

        private static List<Integer> validMoves(int[] b, int p) {
            List<Integer> res = new ArrayList<>();
            for (int i = 0; i < 64; i++) if (!flipsForMove(b, i, p).isEmpty()) res.add(i);
            return res;
        }

        private void applyReversi(int idx, int player) {
            List<Integer> flips = flipsForMove(board, idx, player);
            if (flips.isEmpty()) return;
            board[idx] = player;
            for (int f : flips) board[f] = player;
            if (!validMoves(board, 1 - player).isEmpty()) turn = 1 - player;
            else if (!validMoves(board, player).isEmpty()) turn = player;
            else {
                int c0 = 0, c1 = 0;
                for (int v : board) { if (v == 0) c0++; else if (v == 1) c1++; }
                if (c0 == c1) { isDraw = true; ctx.onRoundFinished(null); }
                else { winner = c0 > c1 ? 0 : 1; ctx.onRoundFinished(winner); }
            }
            if (ctx.isBotMode && turn == 1 && winner == null && !isDraw) {
                botTimer = runLater(420, () -> {
                    List<Integer> ms = validMoves(board, 1);
                    if (ms.isEmpty()) return;
                    int chosen = ms.stream().filter(i -> i == 0 || i == 7 || i == 56 || i == 63).findFirst()
                        .orElse(ms.stream().max((a, b2) -> Integer.compare(flipsForMove(board, a, 1).size(), flipsForMove(board, b2, 1).size())).get());
                    applyReversi(chosen, 1);
                });
            }
            refresh();
            canvas.repaint();
        }

        private void refresh() {
            int c0 = 0, c1 = 0;
            for (int v : board) { if (v == 0) c0++; else if (v == 1) c1++; }
            DesktopGameBridge.updateTurnBanner(banner, bTxt, bExt, turn, ctx.myPlayerIndex, winner, isDraw, ctx.myName, ctx.opponentName, "Qora " + c0 + " : Oq " + c1);
        }

        @Override public void onIncomingEvent(JsonObj p) { applyReversi(p.getInt("idx"), p.getInt("player")); }
        @Override public void onRematch() { board = initReversi(); turn = 0; winner = null; isDraw = false; refresh(); canvas.repaint(); }
        @Override public void disposeGame() { if (botTimer != null) botTimer.stop(); }
    }
}

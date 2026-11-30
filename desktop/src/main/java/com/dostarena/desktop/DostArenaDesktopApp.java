package com.dostarena.desktop;

import com.dostarena.desktop.DesktopAudio.RecordedVoice;
import com.dostarena.desktop.DesktopCatalog.GameCategory;
import com.dostarena.desktop.DesktopCatalog.GameId;
import com.dostarena.desktop.DesktopCatalog.GameInfo;
import com.dostarena.desktop.DesktopGameBridge.DesktopChatPanel;
import com.dostarena.desktop.DesktopGameBridge.GamePanelContract;
import com.dostarena.desktop.DesktopGameBridge.SessionContext;
import com.dostarena.desktop.DesktopJson.JsonObj;
import com.dostarena.desktop.DesktopNetwork.ChatMessage;
import com.dostarena.desktop.DesktopNetwork.ConnPhase;
import com.dostarena.desktop.DesktopNetwork.DesktopMultiplayerManager;
import com.dostarena.desktop.DesktopNetwork.HotspotStatus;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.Toolkit;
import java.awt.datatransfer.StringSelection;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.awt.geom.Ellipse2D;
import java.util.UUID;
import java.util.prefs.Preferences;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.UIManager;

public final class DostArenaDesktopApp {

    private static final String CARD_HOME = "HOME";
    private static final String CARD_MODE = "MODE";
    private static final String CARD_WIFI_ROLE = "WIFI_ROLE";
    private static final String CARD_HOST_LOBBY = "HOST_LOBBY";
    private static final String CARD_CLIENT_JOIN = "CLIENT_JOIN";
    private static final String CARD_CLIENT_WAITING = "CLIENT_WAITING";
    private static final String CARD_ARENA = "ARENA";

    private static final Preferences PREFS = Preferences.userNodeForPackage(DostArenaDesktopApp.class);
    private static final String PREF_DEVICE_NAME = "device_name";

    private final JFrame frame = new JFrame("Doʻst Arena");
    private final CardLayout cards = new CardLayout();
    private final JPanel rootCards = new JPanel(cards);

    private final DesktopMultiplayerManager multiplayer = new DesktopMultiplayerManager();
    private final DesktopAudio audio = new DesktopAudio();

    private String deviceName;
    private GameId selectedGame = GameId.TIC_TAC_TOE;
    private GameCategory selectedCategory = GameCategory.ALL;
    private boolean isBotMode = true;
    private boolean isHostRole = true;
    private int p1Score = 0;
    private int p2Score = 0;
    private int unreadChatCount = 0;
    private boolean isChatVisible = false;
    private String currentCard = CARD_HOME;

    private HotspotStatus hotspotStatus = new HotspotStatus(false, null, null, null);
    private ConnPhase connPhase = ConnPhase.IDLE;
    private String connIp = "";
    private String peerName = "Raqib";
    private String connError = null;

    // Home UI refs
    private JButton deviceNameBtn;
    private JPanel categoryRow;
    private JPanel homeGridPanel;
    private JScrollPane homeScroll;

    // Mode Select refs
    private JLabel modeTopTitle;
    private JPanel modeHeroArt;
    private JLabel modeGameTitle;
    private JLabel modeGameTag;
    private JLabel modeGameDesc;

    // Wifi Role refs
    private JLabel wifiRoleTitle;

    // Host Lobby refs
    private JLabel hostTopTitle;
    private JPanel hostBodyContainer;
    private Timer hotspotPollTimer;

    // Client Join refs
    private JLabel joinTopTitle;
    private JTextField joinIpField;
    private JPanel joinChipsPanel;
    private JLabel joinErrorLabel;
    private JButton joinSearchBtn;

    // Client Waiting refs
    private JLabel waitingTopTitle;
    private JLabel waitingHostLabel;
    private RadarPulsePanel radarPulsePanel;

    // Arena refs
    private JLabel arenaTitleLabel;
    private JLabel arenaSubLabel;
    private JLabel arenaScoreLabel;
    private JLabel arenaConnWarnLabel;
    private JPanel arenaBoardHost;
    private GamePanelContract activeGamePanel;
    private DesktopChatPanel chatPanel;
    private JButton arenaChatBtn;
    private JButton arenaHudMicBtn;
    private JLabel arenaHudMicHint;

    public static void main(String[] args) {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {
        }
        DesktopCatalog.loadResources();
        SwingUtilities.invokeLater(() -> new DostArenaDesktopApp().show());
    }

    private DostArenaDesktopApp() {
        String defaultHost = System.getProperty("user.name", "Kompyuter");
        if (defaultHost == null || defaultHost.trim().isEmpty()) defaultHost = "Kompyuter";
        deviceName = PREFS.get(PREF_DEVICE_NAME, defaultHost);

        frame.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        frame.setSize(980, 760);
        frame.setMinimumSize(new Dimension(740, 580));
        if (DesktopCatalog.APP_ICON != null) {
            frame.setIconImage(DesktopCatalog.APP_ICON);
        }
        frame.getContentPane().setBackground(DesktopCatalog.WARM_IVORY);

        buildHomeScreen();
        buildModeSelectScreen();
        buildWifiRoleScreen();
        buildHostLobbyScreen();
        buildClientJoinScreen();
        buildClientWaitingScreen();
        buildArenaScreen();

        frame.setContentPane(rootCards);
        frame.setLocationRelativeTo(null);

        setupMultiplayerListener();
        hotspotPollTimer = new Timer(1500, e -> {
            if (CARD_HOST_LOBBY.equals(currentCard)) {
                refreshHotspotAndRebuild(false);
            }
        });

        frame.addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                cleanupAndExit();
            }
        });
    }

    private void show() {
        navigateTo(CARD_HOME);
        frame.setVisible(true);
    }

    private void cleanupAndExit() {
        try { hotspotPollTimer.stop(); } catch (Exception ignored) {}
        if (radarPulsePanel != null) radarPulsePanel.setActive(false);
        if (activeGamePanel != null) activeGamePanel.disposeGame();
        audio.stopPlayback(null);
        multiplayer.closeConnection();
    }

    private void navigateTo(String cardName) {
        currentCard = cardName;
        if (radarPulsePanel != null) {
            radarPulsePanel.setActive(CARD_CLIENT_WAITING.equals(cardName));
        }
        if (CARD_HOST_LOBBY.equals(cardName)) {
            hotspotPollTimer.start();
        } else {
            hotspotPollTimer.stop();
        }
        cards.show(rootCards, cardName);
    }

    // ==================== MULTIPLAYER LISTENER ====================

    private void setupMultiplayerListener() {
        multiplayer.addListener(new DesktopNetwork.Listener() {
            @Override
            public void onConnectionState(ConnPhase phase, String ip, String peer, String errorMsg, boolean isHost) {
                connPhase = phase;
                connIp = ip;
                if (peer != null && !peer.isEmpty()) peerName = peer;
                connError = errorMsg;

                if (CARD_HOST_LOBBY.equals(currentCard)) {
                    rebuildHostLobbyBody();
                } else if (CARD_CLIENT_JOIN.equals(currentCard)) {
                    updateClientJoinState();
                    if (phase == ConnPhase.CONNECTED_WAITING_HOST) {
                        waitingTopTitle.setText(DesktopCatalog.byId(selectedGame).titleUz);
                        waitingHostLabel.setText("Hotspot egasi (" + peerName + ") oʻyinni boshlashini kutmoqda...");
                        navigateTo(CARD_CLIENT_WAITING);
                    }
                } else if (CARD_ARENA.equals(currentCard)) {
                    if (phase == ConnPhase.ERROR && !isBotMode) {
                        arenaConnWarnLabel.setText(errorMsg != null ? errorMsg : "Aloqa uzildi");
                        arenaConnWarnLabel.setVisible(true);
                    } else {
                        arenaConnWarnLabel.setVisible(false);
                    }
                }
            }

            @Override
            public void onStartGame(GameId gameId, boolean isHost) {
                selectedGame = gameId;
                isBotMode = false;
                isHostRole = isHost;
                launchGameArena();
            }

            @Override
            public void onGameEvent(JsonObj payload) {
                if (activeGamePanel != null) {
                    activeGamePanel.onIncomingEvent(payload);
                }
            }

            @Override
            public void onRematch() {
                if (activeGamePanel != null) {
                    activeGamePanel.onRematch();
                }
            }

            @Override
            public void onChatMessage(ChatMessage msg) {
                if (chatPanel != null) {
                    chatPanel.addMessage(msg);
                    if (!isChatVisible) {
                        unreadChatCount++;
                        updateArenaChatButton();
                    }
                }
            }
        });
    }

    // ==================== 1. HOME SCREEN ====================

    private void buildHomeScreen() {
        JPanel page = new JPanel(new BorderLayout());
        page.setBackground(DesktopCatalog.WARM_IVORY);

        JPanel centered = wrapMaxWidth(page, 900);
        centered.setLayout(new BorderLayout(0, 12));
        centered.setBorder(BorderFactory.createEmptyBorder(18, 22, 16, 22));

        // Top Header + Categories
        JPanel top = new JPanel();
        top.setOpaque(false);
        top.setLayout(new BoxLayout(top, BoxLayout.Y_AXIS));

        JPanel titleRow = new JPanel(new BorderLayout(12, 0));
        titleRow.setOpaque(false);
        JPanel leftTitles = new JPanel();
        leftTitles.setOpaque(false);
        leftTitles.setLayout(new BoxLayout(leftTitles, BoxLayout.Y_AXIS));
        JLabel appTitle = new JLabel("Doʻst Arena");
        appTitle.setFont(DesktopCatalog.outfit(30f, true));
        appTitle.setForeground(DesktopCatalog.TEXT_PRIMARY);
        JLabel appSub = new JLabel("20 xil oflayn va Wi-Fi Hotspot oʻyinlari • Kompyuter va Telefon uchun");
        appSub.setFont(DesktopCatalog.jakarta(14f, false));
        appSub.setForeground(DesktopCatalog.TEXT_SECONDARY);
        leftTitles.add(appTitle);
        leftTitles.add(Box.createVerticalStrut(2));
        leftTitles.add(appSub);
        titleRow.add(leftTitles, BorderLayout.CENTER);

        deviceNameBtn = DesktopGameBridge.createStyledButton("Kompyuter: " + deviceName, DesktopCatalog.TOASTED_PARCHMENT, DesktopCatalog.TEXT_PRIMARY);
        deviceNameBtn.addActionListener(e -> promptDeviceName());
        JPanel rightWrap = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 4));
        rightWrap.setOpaque(false);
        rightWrap.add(deviceNameBtn);
        titleRow.add(rightWrap, BorderLayout.EAST);

        top.add(titleRow);
        top.add(Box.createVerticalStrut(12));

        categoryRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        categoryRow.setOpaque(false);
        rebuildCategoryChips();
        top.add(categoryRow);

        centered.add(top, BorderLayout.NORTH);

        homeGridPanel = new JPanel(new GridLayout(0, 2, 14, 14));
        homeGridPanel.setOpaque(false);
        homeGridPanel.setBorder(BorderFactory.createEmptyBorder(4, 2, 14, 2));
        rebuildHomeGrid();

        JPanel gridHolder = new JPanel(new BorderLayout());
        gridHolder.setOpaque(false);
        gridHolder.add(homeGridPanel, BorderLayout.NORTH);

        homeScroll = new JScrollPane(gridHolder);
        homeScroll.setBorder(null);
        homeScroll.getViewport().setBackground(DesktopCatalog.WARM_IVORY);
        homeScroll.getVerticalScrollBar().setUnitIncrement(18);
        centered.add(homeScroll, BorderLayout.CENTER);

        rootCards.add(page, CARD_HOME);
    }

    private void promptDeviceName() {
        String res = (String) JOptionPane.showInputDialog(
            frame,
            "Bu nom Wi-Fi orqali ulanganda doʻstingiz ekranida koʻrinadi:",
            "Qurilma nomi",
            JOptionPane.PLAIN_MESSAGE,
            null,
            null,
            deviceName
        );
        if (res != null && !res.trim().isEmpty()) {
            deviceName = res.trim();
            PREFS.put(PREF_DEVICE_NAME, deviceName);
            deviceNameBtn.setText("Kompyuter: " + deviceName);
        }
    }

    private void rebuildCategoryChips() {
        categoryRow.removeAll();
        for (GameCategory cat : GameCategory.values()) {
            boolean sel = (cat == selectedCategory);
            JButton chip = DesktopGameBridge.createStyledButton(
                cat.labelUz,
                sel ? DesktopCatalog.TERRACOTTA_RED : DesktopCatalog.TOASTED_PARCHMENT,
                sel ? Color.WHITE : DesktopCatalog.TEXT_PRIMARY
            );
            chip.addActionListener(e -> {
                selectedCategory = cat;
                rebuildCategoryChips();
                rebuildHomeGrid();
            });
            categoryRow.add(chip);
        }
        categoryRow.revalidate();
        categoryRow.repaint();
    }

    private void rebuildHomeGrid() {
        homeGridPanel.removeAll();
        for (GameInfo game : DesktopCatalog.ALL_GAMES) {
            if (selectedCategory != GameCategory.ALL && game.category != selectedCategory) continue;
            homeGridPanel.add(new GameGridCard(game));
        }
        homeGridPanel.revalidate();
        homeGridPanel.repaint();
    }

    private final class GameGridCard extends JPanel {
        private final GameInfo game;
        private boolean hovered = false;

        GameGridCard(GameInfo game) {
            super(new BorderLayout(0, 6));
            this.game = game;
            setOpaque(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setBorder(BorderFactory.createEmptyBorder(8, 8, 12, 8));
            setPreferredSize(new Dimension(260, 238));

            JPanel art = new JPanel() {
                @Override
                protected void paintComponent(Graphics g) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    java.awt.Shape clip = new java.awt.geom.RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), 16, 16);
                    g2.setClip(clip);
                    DesktopArtwork.paintCardArtwork(g2, game, getWidth(), getHeight());
                    // Wi-Fi badge top-right
                    int bx = getWidth() - 34, by = 8;
                    g2.setColor(new Color(250, 246, 240, 225));
                    g2.fillOval(bx, by, 26, 26);
                    g2.setColor(DesktopCatalog.TERRACOTTA_RED);
                    g2.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                    g2.drawArc(bx + 5, by + 6, 16, 14, 35, 110);
                    g2.drawArc(bx + 8, by + 10, 10, 9, 35, 110);
                    g2.fillOval(bx + 11, by + 17, 4, 4);
                    g2.dispose();
                }
            };
            art.setOpaque(false);
            art.setPreferredSize(new Dimension(240, 160));
            add(art, BorderLayout.CENTER);

            JPanel texts = new JPanel();
            texts.setOpaque(false);
            texts.setLayout(new BoxLayout(texts, BoxLayout.Y_AXIS));
            texts.setBorder(BorderFactory.createEmptyBorder(2, 6, 0, 6));
            JLabel title = new JLabel(game.titleUz);
            title.setFont(DesktopCatalog.outfit(16f, true));
            title.setForeground(DesktopCatalog.TEXT_PRIMARY);
            JLabel tag = new JLabel(game.shortTagUz);
            tag.setFont(DesktopCatalog.jakarta(12f, false));
            tag.setForeground(DesktopCatalog.TEXT_SECONDARY);
            texts.add(title);
            texts.add(Box.createVerticalStrut(2));
            texts.add(tag);
            add(texts, BorderLayout.SOUTH);

            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseEntered(MouseEvent e) {
                    hovered = true;
                    repaint();
                }

                @Override
                public void mouseExited(MouseEvent e) {
                    hovered = false;
                    repaint();
                }

                @Override
                public void mouseClicked(MouseEvent e) {
                    openModeSelect(game.id);
                }
            });
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(new Color(35, 24, 18, hovered ? 32 : 16));
            g2.fillRoundRect(2, 4, getWidth() - 4, getHeight() - 4, 22, 22);
            g2.setColor(DesktopCatalog.CARD_SURFACE);
            g2.fillRoundRect(0, 0, getWidth() - 2, getHeight() - 4, 20, 20);
            g2.setColor(hovered ? DesktopCatalog.TERRACOTTA_RED : DesktopCatalog.SOFT_STONE);
            g2.setStroke(new BasicStroke(hovered ? 1.8f : 1.1f));
            g2.drawRoundRect(0, 0, getWidth() - 2, getHeight() - 4, 20, 20);
            g2.dispose();
        }
    }

    // ==================== 2. MODE SELECT SCREEN ====================

    private void buildModeSelectScreen() {
        JPanel page = new JPanel(new BorderLayout());
        page.setBackground(DesktopCatalog.WARM_IVORY);
        JPanel centered = wrapMaxWidth(page, 640);
        centered.setLayout(new BorderLayout(0, 14));
        centered.setBorder(BorderFactory.createEmptyBorder(16, 22, 20, 22));

        modeTopTitle = new JLabel();
        centered.add(createSubpageTopBar(modeTopTitle, () -> navigateTo(CARD_HOME)), BorderLayout.NORTH);

        JPanel content = new JPanel();
        content.setOpaque(false);
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));

        modeHeroArt = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setClip(new java.awt.geom.RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), 22, 22));
                DesktopArtwork.paintCardArtwork(g2, DesktopCatalog.byId(selectedGame), getWidth(), getHeight());
                g2.dispose();
            }
        };
        modeHeroArt.setOpaque(false);
        modeHeroArt.setPreferredSize(new Dimension(560, 210));
        modeHeroArt.setMaximumSize(new Dimension(Integer.MAX_VALUE, 210));
        modeHeroArt.setAlignmentX(Component.LEFT_ALIGNMENT);
        content.add(modeHeroArt);
        content.add(Box.createVerticalStrut(14));

        modeGameTitle = new JLabel();
        modeGameTitle.setFont(DesktopCatalog.outfit(26f, true));
        modeGameTitle.setForeground(DesktopCatalog.TEXT_PRIMARY);
        modeGameTitle.setAlignmentX(Component.LEFT_ALIGNMENT);
        content.add(modeGameTitle);

        modeGameTag = new JLabel();
        modeGameTag.setFont(DesktopCatalog.jakarta(13f, true));
        modeGameTag.setForeground(DesktopCatalog.TERRACOTTA_RED);
        modeGameTag.setAlignmentX(Component.LEFT_ALIGNMENT);
        content.add(modeGameTag);
        content.add(Box.createVerticalStrut(6));

        modeGameDesc = new JLabel();
        modeGameDesc.setFont(DesktopCatalog.jakarta(14f, false));
        modeGameDesc.setForeground(DesktopCatalog.TEXT_SECONDARY);
        modeGameDesc.setAlignmentX(Component.LEFT_ALIGNMENT);
        content.add(modeGameDesc);
        content.add(Box.createVerticalStrut(18));

        JLabel chooseLbl = new JLabel("Oʻyin turini tanlang");
        chooseLbl.setFont(DesktopCatalog.outfit(17f, true));
        chooseLbl.setForeground(DesktopCatalog.TEXT_PRIMARY);
        chooseLbl.setAlignmentX(Component.LEFT_ALIGNMENT);
        content.add(chooseLbl);
        content.add(Box.createVerticalStrut(10));

        content.add(createOptionCard(
            "Bot orqali oʻynash",
            "Sunʼiy intellektga qarshi bir oʻzingiz oflayn oʻynang",
            "BOT",
            DesktopCatalog.BRUSHED_BRASS,
            () -> {
                isBotMode = true;
                isHostRole = true;
                p1Score = 0;
                p2Score = 0;
                launchGameArena();
            }
        ));
        content.add(Box.createVerticalStrut(12));
        content.add(createOptionCard(
            "Wi-Fi orqali oʻynash",
            "Telefon va kompyuterni Hotspot / Wi-Fi orqali ulab, chat va ovozli xabar bilan oʻynang",
            "Wi-Fi",
            DesktopCatalog.TERRACOTTA_RED,
            () -> {
                p1Score = 0;
                p2Score = 0;
                wifiRoleTitle.setText(DesktopCatalog.byId(selectedGame).titleUz + " • Wi-Fi ulanish");
                navigateTo(CARD_WIFI_ROLE);
            }
        ));

        JScrollPane sc = new JScrollPane(content);
        sc.setBorder(null);
        sc.getViewport().setBackground(DesktopCatalog.WARM_IVORY);
        centered.add(sc, BorderLayout.CENTER);
        rootCards.add(page, CARD_MODE);
    }

    private void openModeSelect(GameId gameId) {
        selectedGame = gameId;
        GameInfo g = DesktopCatalog.byId(gameId);
        modeTopTitle.setText(g.titleUz);
        modeGameTitle.setText(g.titleUz);
        modeGameTag.setText(g.shortTagUz);
        modeGameDesc.setText("<html><body style='width:520px'>" + g.descriptionUz + "</body></html>");
        modeHeroArt.repaint();
        navigateTo(CARD_MODE);
    }

    // ==================== 3. WIFI ROLE SELECT SCREEN ====================

    private void buildWifiRoleScreen() {
        JPanel page = new JPanel(new BorderLayout());
        page.setBackground(DesktopCatalog.WARM_IVORY);
        JPanel centered = wrapMaxWidth(page, 640);
        centered.setLayout(new BorderLayout(0, 14));
        centered.setBorder(BorderFactory.createEmptyBorder(16, 22, 20, 22));

        wifiRoleTitle = new JLabel();
        centered.add(createSubpageTopBar(wifiRoleTitle, () -> navigateTo(CARD_MODE)), BorderLayout.NORTH);

        JPanel content = new JPanel();
        content.setOpaque(false);
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));

        JLabel h = new JLabel("Qaysi qurilma boʻlasiz?");
        h.setFont(DesktopCatalog.outfit(25f, true));
        h.setForeground(DesktopCatalog.TEXT_PRIMARY);
        h.setAlignmentX(Component.LEFT_ALIGNMENT);
        content.add(h);
        content.add(Box.createVerticalStrut(6));

        JLabel sub = new JLabel("<html><body style='width:520px'>Birinchi oʻyinchi Hotspotni yoqib xona yaratadi, ikkinchi oʻyinchi esa oʻsha Hotspotga Wi-Fi orqali ulanib IP manzilni kiritadi.</body></html>");
        sub.setFont(DesktopCatalog.jakarta(14f, false));
        sub.setForeground(DesktopCatalog.TEXT_SECONDARY);
        sub.setAlignmentX(Component.LEFT_ALIGNMENT);
        content.add(sub);
        content.add(Box.createVerticalStrut(18));

        content.add(createOptionCard(
            "Hotspot (Xost)",
            "Birinchi bosiladi • Hotspotni tekshiradi va IP manzil beradi",
            "XOST",
            DesktopCatalog.BRUSHED_BRASS,
            () -> {
                isHostRole = true;
                hostTopTitle.setText(DesktopCatalog.byId(selectedGame).titleUz + " • Hotspot");
                navigateTo(CARD_HOST_LOBBY);
                refreshHotspotAndRebuild(true);
            }
        ));
        content.add(Box.createVerticalStrut(12));
        content.add(createOptionCard(
            "Wi-Fi (Ulanish)",
            "Hotspotga ulanib, berilgan IP manzil orqali oʻyinga kiradi",
            "WI-FI",
            DesktopCatalog.FOREST_EMERALD,
            () -> {
                isHostRole = false;
                openClientJoin();
            }
        ));

        centered.add(content, BorderLayout.CENTER);
        rootCards.add(page, CARD_WIFI_ROLE);
    }

    // ==================== 4. HOST LOBBY SCREEN ====================

    private void buildHostLobbyScreen() {
        JPanel page = new JPanel(new BorderLayout());
        page.setBackground(DesktopCatalog.WARM_IVORY);
        JPanel centered = wrapMaxWidth(page, 640);
        centered.setLayout(new BorderLayout(0, 14));
        centered.setBorder(BorderFactory.createEmptyBorder(16, 22, 20, 22));

        hostTopTitle = new JLabel();
        centered.add(createSubpageTopBar(hostTopTitle, () -> {
            multiplayer.closeConnection();
            navigateTo(CARD_WIFI_ROLE);
        }), BorderLayout.NORTH);

        hostBodyContainer = new JPanel();
        hostBodyContainer.setOpaque(false);
        hostBodyContainer.setLayout(new BoxLayout(hostBodyContainer, BoxLayout.Y_AXIS));

        JScrollPane sc = new JScrollPane(hostBodyContainer);
        sc.setBorder(null);
        sc.getViewport().setBackground(DesktopCatalog.WARM_IVORY);
        centered.add(sc, BorderLayout.CENTER);

        rootCards.add(page, CARD_HOST_LOBBY);
    }

    private void refreshHotspotAndRebuild(boolean forceRestartIfOn) {
        HotspotStatus status = DesktopNetwork.inspectHotspotStatus();
        boolean changed = (status.isHotspotOn != hotspotStatus.isHotspotOn)
            || !java.util.Objects.equals(status.hotspotIp, hotspotStatus.hotspotIp)
            || !java.util.Objects.equals(status.wifiClientIp, hotspotStatus.wifiClientIp);
        hotspotStatus = status;

        if (status.isHotspotOn && (connPhase == ConnPhase.IDLE || forceRestartIfOn)) {
            String ip = status.hotspotIp != null ? status.hotspotIp : "192.168.137.1";
            multiplayer.startHosting(ip, deviceName, selectedGame);
        }
        if (changed || forceRestartIfOn) {
            rebuildHostLobbyBody();
        }
    }

    private void rebuildHostLobbyBody() {
        hostBodyContainer.removeAll();
        if (!hotspotStatus.isHotspotOn && connPhase == ConnPhase.IDLE) {
            JPanel card = createTintedBox(new Color(0xF9, 0xEA, 0xE7), DesktopCatalog.TERRACOTTA_RED);
            card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));

            JLabel title = new JLabel("Hotspot oʻchiq");
            title.setFont(DesktopCatalog.outfit(24f, true));
            title.setForeground(DesktopCatalog.TERRACOTTA_RED);
            title.setAlignmentX(Component.CENTER_ALIGNMENT);
            card.add(title);
            card.add(Box.createVerticalStrut(8));

            JLabel msg = new JLabel("<html><body style='text-align:center;width:440px'>Iltimos, kompyuterdan Mobile Hotspotni yoqing yoki telefoningiz bilan bir Wi-Fi tarmogʻiga ulaning. Yoqilgach avtomatik ravishda IP manzil chiqadi.</body></html>");
            msg.setFont(DesktopCatalog.jakarta(14f, false));
            msg.setForeground(DesktopCatalog.TEXT_PRIMARY);
            msg.setAlignmentX(Component.CENTER_ALIGNMENT);
            card.add(msg);
            card.add(Box.createVerticalStrut(16));

            JButton settingsBtn = DesktopGameBridge.createStyledButton("Hotspotni yoqish / Tarmoq sozlamalari", DesktopCatalog.TERRACOTTA_RED, Color.WHITE);
            settingsBtn.setAlignmentX(Component.CENTER_ALIGNMENT);
            settingsBtn.addActionListener(e -> DesktopNetwork.openWindowsNetworkSettings());
            card.add(settingsBtn);
            card.add(Box.createVerticalStrut(10));

            JButton refreshBtn = DesktopGameBridge.createStyledButton("Tekshirish", DesktopCatalog.WARM_LINEN, DesktopCatalog.TEXT_PRIMARY);
            refreshBtn.setAlignmentX(Component.CENTER_ALIGNMENT);
            refreshBtn.addActionListener(e -> refreshHotspotAndRebuild(true));
            card.add(refreshBtn);

            if (hotspotStatus.wifiClientIp != null && !hotspotStatus.wifiClientIp.isEmpty()) {
                card.add(Box.createVerticalStrut(10));
                JButton fallbackBtn = DesktopGameBridge.createStyledButton(
                    "Joriy Wi-Fi tarmogʻida ochish (" + hotspotStatus.wifiClientIp + ")",
                    DesktopCatalog.COBALT_SLATE,
                    Color.WHITE
                );
                fallbackBtn.setAlignmentX(Component.CENTER_ALIGNMENT);
                fallbackBtn.addActionListener(e -> {
                    hotspotStatus = new HotspotStatus(true, hotspotStatus.wifiClientIp, hotspotStatus.wifiClientIp, hotspotStatus.suggestedGatewayIp);
                    multiplayer.startHosting(hotspotStatus.wifiClientIp, deviceName, selectedGame);
                    rebuildHostLobbyBody();
                });
                card.add(fallbackBtn);
            }

            hostBodyContainer.add(card);
        } else {
            String displayIp = (hotspotStatus.hotspotIp != null && !hotspotStatus.hotspotIp.isEmpty())
                ? hotspotStatus.hotspotIp : (!connIp.isEmpty() ? connIp : "192.168.137.1");

            JPanel onCard = createTintedBox(DesktopCatalog.EMERALD_LIGHT, DesktopCatalog.FOREST_EMERALD);
            onCard.setLayout(new BoxLayout(onCard, BoxLayout.Y_AXIS));

            JLabel title = new JLabel("Hotspot yoniq");
            title.setFont(DesktopCatalog.outfit(22f, true));
            title.setForeground(DesktopCatalog.FOREST_EMERALD);
            title.setAlignmentX(Component.CENTER_ALIGNMENT);
            onCard.add(title);
            onCard.add(Box.createVerticalStrut(6));

            JLabel hint = new JLabel("IP manzil (doʻstingizga ayting, nusxalash uchun bosing):");
            hint.setFont(DesktopCatalog.jakarta(13f, false));
            hint.setForeground(DesktopCatalog.TEXT_SECONDARY);
            hint.setAlignmentX(Component.CENTER_ALIGNMENT);
            onCard.add(hint);
            onCard.add(Box.createVerticalStrut(10));

            JButton ipCopyBtn = DesktopGameBridge.createStyledButton(displayIp + "  (Nusxalash)", DesktopCatalog.CARD_SURFACE, DesktopCatalog.TEXT_PRIMARY);
            ipCopyBtn.setFont(DesktopCatalog.mono(22f, true));
            ipCopyBtn.setAlignmentX(Component.CENTER_ALIGNMENT);
            ipCopyBtn.addActionListener(e -> {
                Toolkit.getDefaultToolkit().getSystemClipboard().setContents(new StringSelection(displayIp), null);
                ipCopyBtn.setText(displayIp + "  (Nusxalandi!)");
            });
            onCard.add(ipCopyBtn);
            hostBodyContainer.add(onCard);
            hostBodyContainer.add(Box.createVerticalStrut(16));

            if (connPhase == ConnPhase.CLIENT_CONNECTED) {
                JPanel peerCard = createTintedBox(DesktopCatalog.CARD_SURFACE, DesktopCatalog.FOREST_EMERALD);
                peerCard.setLayout(new BoxLayout(peerCard, BoxLayout.Y_AXIS));

                JLabel lbl = new JLabel("Ulangan qurilma:");
                lbl.setFont(DesktopCatalog.jakarta(13f, true));
                lbl.setForeground(DesktopCatalog.TEXT_SECONDARY);
                lbl.setAlignmentX(Component.CENTER_ALIGNMENT);
                peerCard.add(lbl);

                JLabel pLbl = new JLabel(peerName);
                pLbl.setFont(DesktopCatalog.outfit(26f, true));
                pLbl.setForeground(DesktopCatalog.TEXT_PRIMARY);
                pLbl.setAlignmentX(Component.CENTER_ALIGNMENT);
                peerCard.add(pLbl);
                peerCard.add(Box.createVerticalStrut(16));

                JButton startBtn = DesktopGameBridge.createStyledButton("Oʻynash", DesktopCatalog.FOREST_EMERALD, Color.WHITE);
                startBtn.setFont(DesktopCatalog.outfit(17f, true));
                startBtn.setAlignmentX(Component.CENTER_ALIGNMENT);
                startBtn.addActionListener(e -> multiplayer.hostLaunchGame(selectedGame));
                peerCard.add(startBtn);
                hostBodyContainer.add(peerCard);
            } else if (connPhase == ConnPhase.ERROR && connError != null) {
                JLabel errLbl = new JLabel(connError);
                errLbl.setFont(DesktopCatalog.jakarta(14f, true));
                errLbl.setForeground(DesktopCatalog.TERRACOTTA_RED);
                hostBodyContainer.add(errLbl);
            } else {
                JPanel waitCard = createTintedBox(DesktopCatalog.TOASTED_PARCHMENT, DesktopCatalog.SOFT_STONE);
                waitCard.setLayout(new BoxLayout(waitCard, BoxLayout.Y_AXIS));
                JLabel w1 = new JLabel("Ikkinchi qurilma kutilmoqda...");
                w1.setFont(DesktopCatalog.outfit(17f, true));
                w1.setForeground(DesktopCatalog.TEXT_PRIMARY);
                JLabel w2 = new JLabel("Doʻstingiz telefonda Wi-Fi orqali ulanib, yuqoridagi IP manzilni kiritsin.");
                w2.setFont(DesktopCatalog.jakarta(13f, false));
                w2.setForeground(DesktopCatalog.TEXT_SECONDARY);
                waitCard.add(w1);
                waitCard.add(Box.createVerticalStrut(4));
                waitCard.add(w2);
                hostBodyContainer.add(waitCard);
            }
        }
        hostBodyContainer.revalidate();
        hostBodyContainer.repaint();
    }

    // ==================== 5. CLIENT JOIN SCREEN ====================

    private void buildClientJoinScreen() {
        JPanel page = new JPanel(new BorderLayout());
        page.setBackground(DesktopCatalog.WARM_IVORY);
        JPanel centered = wrapMaxWidth(page, 640);
        centered.setLayout(new BorderLayout(0, 14));
        centered.setBorder(BorderFactory.createEmptyBorder(16, 22, 20, 22));

        joinTopTitle = new JLabel();
        centered.add(createSubpageTopBar(joinTopTitle, () -> {
            multiplayer.closeConnection();
            navigateTo(CARD_WIFI_ROLE);
        }), BorderLayout.NORTH);

        JPanel content = new JPanel();
        content.setOpaque(false);
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));

        JLabel h = new JLabel("IP manzilni kiriting");
        h.setFont(DesktopCatalog.outfit(25f, true));
        h.setForeground(DesktopCatalog.TEXT_PRIMARY);
        h.setAlignmentX(Component.LEFT_ALIGNMENT);
        content.add(h);
        content.add(Box.createVerticalStrut(6));

        JLabel desc = new JLabel("<html><body style='width:520px'>Avval telefonning Hotspot Wi-Fi tarmogʻiga kompyuterdan ulaning, soʻngra telefon ekranidagi IP manzilni yozing.</body></html>");
        desc.setFont(DesktopCatalog.jakarta(14f, false));
        desc.setForeground(DesktopCatalog.TEXT_SECONDARY);
        desc.setAlignmentX(Component.LEFT_ALIGNMENT);
        content.add(desc);
        content.add(Box.createVerticalStrut(14));

        joinIpField = new JTextField();
        joinIpField.setFont(DesktopCatalog.mono(18f, true));
        joinIpField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 48));
        joinIpField.setPreferredSize(new Dimension(480, 48));
        joinIpField.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(DesktopCatalog.SOFT_STONE, 2),
            BorderFactory.createEmptyBorder(6, 12, 6, 12)
        ));
        joinIpField.setAlignmentX(Component.LEFT_ALIGNMENT);
        joinIpField.addActionListener(e -> triggerClientSearch());
        content.add(joinIpField);
        content.add(Box.createVerticalStrut(10));

        joinChipsPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        joinChipsPanel.setOpaque(false);
        joinChipsPanel.setAlignmentX(Component.LEFT_ALIGNMENT);
        joinChipsPanel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 46));
        content.add(joinChipsPanel);
        content.add(Box.createVerticalStrut(10));

        joinErrorLabel = new JLabel();
        joinErrorLabel.setFont(DesktopCatalog.jakarta(13f, true));
        joinErrorLabel.setForeground(DesktopCatalog.TERRACOTTA_RED);
        joinErrorLabel.setVisible(false);
        joinErrorLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        content.add(joinErrorLabel);
        content.add(Box.createVerticalStrut(14));

        joinSearchBtn = DesktopGameBridge.createStyledButton("Qidirish", DesktopCatalog.TERRACOTTA_RED, Color.WHITE);
        joinSearchBtn.setFont(DesktopCatalog.outfit(16f, true));
        joinSearchBtn.setAlignmentX(Component.LEFT_ALIGNMENT);
        joinSearchBtn.addActionListener(e -> triggerClientSearch());
        content.add(joinSearchBtn);

        centered.add(content, BorderLayout.CENTER);
        rootCards.add(page, CARD_CLIENT_JOIN);
    }

    private void openClientJoin() {
        hotspotStatus = DesktopNetwork.inspectHotspotStatus();
        connPhase = ConnPhase.IDLE;
        connError = null;
        joinTopTitle.setText(DesktopCatalog.byId(selectedGame).titleUz + " • Wi-Fi orqali kirish");
        if (hotspotStatus.suggestedGatewayIp != null && !hotspotStatus.suggestedGatewayIp.isEmpty()) {
            joinIpField.setText(hotspotStatus.suggestedGatewayIp);
        } else if (joinIpField.getText().trim().isEmpty()) {
            joinIpField.setText("192.168.43.1");
        }
        joinChipsPanel.removeAll();
        if (hotspotStatus.suggestedGatewayIp != null) {
            addIpChip("Tarmoq: " + hotspotStatus.suggestedGatewayIp, hotspotStatus.suggestedGatewayIp);
        }
        addIpChip("192.168.43.1", "192.168.43.1");
        addIpChip("192.168.137.1", "192.168.137.1");
        joinChipsPanel.revalidate();
        updateClientJoinState();
        navigateTo(CARD_CLIENT_JOIN);
    }

    private void addIpChip(String label, String ip) {
        JButton chip = DesktopGameBridge.createStyledButton(label, DesktopCatalog.TOASTED_PARCHMENT, DesktopCatalog.TEXT_PRIMARY);
        chip.addActionListener(e -> joinIpField.setText(ip));
        joinChipsPanel.add(chip);
    }

    private void triggerClientSearch() {
        String ip = joinIpField.getText().trim();
        if (ip.isEmpty() || connPhase == ConnPhase.SEARCHING) return;
        multiplayer.connectToHost(ip, deviceName, selectedGame);
    }

    private void updateClientJoinState() {
        boolean searching = (connPhase == ConnPhase.SEARCHING);
        joinSearchBtn.setEnabled(!searching);
        joinSearchBtn.setText(searching ? "Qidirilmoqda..." : "Qidirish");
        if (connPhase == ConnPhase.ERROR && connError != null) {
            joinErrorLabel.setText(connError);
            joinErrorLabel.setVisible(true);
        } else {
            joinErrorLabel.setVisible(false);
        }
    }

    // ==================== 6. CLIENT WAITING SCREEN ====================

    private void buildClientWaitingScreen() {
        JPanel page = new JPanel(new BorderLayout());
        page.setBackground(DesktopCatalog.WARM_IVORY);
        JPanel centered = wrapMaxWidth(page, 640);
        centered.setLayout(new BorderLayout(0, 14));
        centered.setBorder(BorderFactory.createEmptyBorder(16, 22, 20, 22));

        waitingTopTitle = new JLabel();
        centered.add(createSubpageTopBar(waitingTopTitle, () -> {
            multiplayer.closeConnection();
            navigateTo(CARD_CLIENT_JOIN);
        }), BorderLayout.NORTH);

        JPanel center = new JPanel();
        center.setOpaque(false);
        center.setLayout(new BoxLayout(center, BoxLayout.Y_AXIS));

        radarPulsePanel = new RadarPulsePanel();
        radarPulsePanel.setAlignmentX(Component.CENTER_ALIGNMENT);
        center.add(Box.createVerticalGlue());
        center.add(radarPulsePanel);
        center.add(Box.createVerticalStrut(16));

        JLabel found = new JLabel("Topildi!");
        found.setFont(DesktopCatalog.outfit(28f, true));
        found.setForeground(DesktopCatalog.FOREST_EMERALD);
        found.setAlignmentX(Component.CENTER_ALIGNMENT);
        center.add(found);
        center.add(Box.createVerticalStrut(8));

        waitingHostLabel = new JLabel("Hotspot egasi oʻyinni boshlashini kutmoqda...");
        waitingHostLabel.setFont(DesktopCatalog.jakarta(16f, true));
        waitingHostLabel.setForeground(DesktopCatalog.TEXT_PRIMARY);
        waitingHostLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        center.add(waitingHostLabel);
        center.add(Box.createVerticalStrut(20));

        JButton cancelBtn = DesktopGameBridge.createStyledButton("Bekor qilish", DesktopCatalog.TOASTED_PARCHMENT, DesktopCatalog.TEXT_PRIMARY);
        cancelBtn.setAlignmentX(Component.CENTER_ALIGNMENT);
        cancelBtn.addActionListener(e -> {
            multiplayer.closeConnection();
            navigateTo(CARD_CLIENT_JOIN);
        });
        center.add(cancelBtn);
        center.add(Box.createVerticalGlue());

        centered.add(center, BorderLayout.CENTER);
        rootCards.add(page, CARD_CLIENT_WAITING);
    }

    private static final class RadarPulsePanel extends JPanel {
        private float phase = 0f;
        private final Timer anim;

        RadarPulsePanel() {
            setOpaque(false);
            setPreferredSize(new Dimension(190, 190));
            setMaximumSize(new Dimension(190, 190));
            anim = new Timer(30, e -> {
                phase += 0.02f;
                if (phase >= 1f) phase -= 1f;
                repaint();
            });
        }

        void setActive(boolean active) {
            if (active && !anim.isRunning()) anim.start();
            else if (!active && anim.isRunning()) anim.stop();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            float cx = getWidth() / 2f;
            float cy = getHeight() / 2f;
            float maxR = Math.min(cx, cy) - 6f;
            float[] rings = {phase, (phase + 0.45f) % 1f};
            for (float p : rings) {
                int alpha = Math.max(0, Math.min(255, (int) ((1f - p) * 140)));
                g2.setColor(new Color(DesktopCatalog.TERRACOTTA_RED.getRed(), DesktopCatalog.TERRACOTTA_RED.getGreen(), DesktopCatalog.TERRACOTTA_RED.getBlue(), alpha));
                g2.setStroke(new BasicStroke(4f));
                float r = 28f + (maxR - 28f) * p;
                g2.draw(new Ellipse2D.Float(cx - r, cy - r, r * 2f, r * 2f));
            }
            g2.setColor(DesktopCatalog.FOREST_EMERALD);
            g2.fill(new Ellipse2D.Float(cx - 38f, cy - 38f, 76f, 76f));
            g2.setColor(Color.WHITE);
            g2.setStroke(new BasicStroke(5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.drawLine((int) (cx - 14), (int) (cy + 1), (int) (cx - 4), (int) (cy + 11));
            g2.drawLine((int) (cx - 4), (int) (cy + 11), (int) (cx + 16), (int) (cy - 11));
            g2.dispose();
        }
    }

    // ==================== 7. GAME ARENA SCREEN ====================

    private void buildArenaScreen() {
        JPanel page = new JPanel(new BorderLayout());
        page.setBackground(DesktopCatalog.WARM_IVORY);

        // Top Bar
        JPanel topBar = new JPanel(new BorderLayout(12, 0));
        topBar.setBackground(DesktopCatalog.WARM_IVORY);
        topBar.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(0, 0, 1, 0, DesktopCatalog.SOFT_STONE),
            BorderFactory.createEmptyBorder(10, 16, 10, 16)
        ));

        JPanel leftGroup = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        leftGroup.setOpaque(false);
        JButton backBtn = DesktopGameBridge.createStyledButton("Chiqish", DesktopCatalog.TOASTED_PARCHMENT, DesktopCatalog.TEXT_PRIMARY);
        backBtn.addActionListener(e -> leaveArena());
        leftGroup.add(backBtn);

        JPanel titles = new JPanel();
        titles.setOpaque(false);
        titles.setLayout(new BoxLayout(titles, BoxLayout.Y_AXIS));
        arenaTitleLabel = new JLabel("Oʻyin");
        arenaTitleLabel.setFont(DesktopCatalog.outfit(18f, true));
        arenaTitleLabel.setForeground(DesktopCatalog.TEXT_PRIMARY);
        arenaSubLabel = new JLabel();
        arenaSubLabel.setFont(DesktopCatalog.jakarta(12f, false));
        arenaSubLabel.setForeground(DesktopCatalog.TEXT_SECONDARY);
        titles.add(arenaTitleLabel);
        titles.add(arenaSubLabel);
        leftGroup.add(titles);
        topBar.add(leftGroup, BorderLayout.WEST);

        JPanel rightGroup = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        rightGroup.setOpaque(false);
        arenaScoreLabel = new JLabel("0 : 0");
        arenaScoreLabel.setFont(DesktopCatalog.mono(16f, true));
        arenaScoreLabel.setForeground(DesktopCatalog.TEXT_PRIMARY);
        arenaScoreLabel.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(DesktopCatalog.SOFT_STONE),
            BorderFactory.createEmptyBorder(6, 12, 6, 12)
        ));
        rightGroup.add(arenaScoreLabel);

        JButton rematchBtn = DesktopGameBridge.createStyledButton("Qayta boshlash", DesktopCatalog.COBALT_SLATE, Color.WHITE);
        rematchBtn.addActionListener(e -> {
            if (!isBotMode) multiplayer.sendRematch();
            if (activeGamePanel != null) activeGamePanel.onRematch();
        });
        rightGroup.add(rematchBtn);
        topBar.add(rightGroup, BorderLayout.EAST);
        page.add(topBar, BorderLayout.NORTH);

        // Center area (board + warning)
        JPanel mainCenter = new JPanel(new BorderLayout(0, 6));
        mainCenter.setOpaque(false);
        arenaConnWarnLabel = new JLabel();
        arenaConnWarnLabel.setFont(DesktopCatalog.jakarta(13f, true));
        arenaConnWarnLabel.setForeground(DesktopCatalog.TERRACOTTA_RED);
        arenaConnWarnLabel.setBorder(BorderFactory.createEmptyBorder(6, 16, 2, 16));
        arenaConnWarnLabel.setVisible(false);
        mainCenter.add(arenaConnWarnLabel, BorderLayout.NORTH);

        arenaBoardHost = new JPanel(new BorderLayout());
        arenaBoardHost.setOpaque(false);
        arenaBoardHost.setBorder(BorderFactory.createEmptyBorder(10, 14, 10, 14));
        JPanel centeredBoard = wrapMaxWidth(mainCenter, 780);
        centeredBoard.setLayout(new BorderLayout());
        centeredBoard.add(arenaBoardHost, BorderLayout.CENTER);
        page.add(mainCenter, BorderLayout.CENTER);

        // Bottom HUD Bar
        JPanel bottomHud = new JPanel(new BorderLayout());
        bottomHud.setBackground(DesktopCatalog.TOASTED_PARCHMENT);
        bottomHud.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(1, 0, 0, 0, DesktopCatalog.SOFT_STONE),
            BorderFactory.createEmptyBorder(8, 16, 8, 16)
        ));

        arenaChatBtn = DesktopGameBridge.createStyledButton("Chat (0)", DesktopCatalog.CARD_SURFACE, DesktopCatalog.TEXT_PRIMARY);
        arenaChatBtn.addActionListener(e -> toggleChatSidebar(!isChatVisible));
        bottomHud.add(arenaChatBtn, BorderLayout.WEST);

        JPanel micRow = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        micRow.setOpaque(false);
        arenaHudMicHint = new JLabel("Ovozli xabar uchun bosib turing");
        arenaHudMicHint.setFont(DesktopCatalog.jakarta(12f, false));
        arenaHudMicHint.setForeground(DesktopCatalog.TEXT_SECONDARY);
        arenaHudMicBtn = DesktopGameBridge.createStyledButton("Bosib gapiring", DesktopCatalog.BRUSHED_BRASS, Color.WHITE);
        arenaHudMicBtn.addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                if (audio.startRecording()) {
                    arenaHudMicBtn.setBackground(DesktopCatalog.TERRACOTTA_RED);
                    arenaHudMicBtn.setText("Yozilmoqda...");
                    arenaHudMicHint.setText("Qoʻyib yuboring");
                    arenaHudMicHint.setForeground(DesktopCatalog.TERRACOTTA_RED);
                }
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                RecordedVoice rec = audio.stopRecording();
                arenaHudMicBtn.setBackground(DesktopCatalog.BRUSHED_BRASS);
                arenaHudMicBtn.setText("Bosib gapiring");
                arenaHudMicHint.setText("Ovozli xabar uchun bosib turing");
                arenaHudMicHint.setForeground(DesktopCatalog.TEXT_SECONDARY);
                if (rec != null) {
                    ChatMessage msg = new ChatMessage(
                        UUID.randomUUID().toString(), deviceName, true, null, rec.base64Audio, rec.durationMs
                    );
                    if (chatPanel != null) chatPanel.addMessage(msg);
                    if (!isBotMode) multiplayer.sendVoiceChat(rec.base64Audio, rec.durationMs);
                }
            }
        });
        micRow.add(arenaHudMicHint);
        micRow.add(arenaHudMicBtn);
        bottomHud.add(micRow, BorderLayout.EAST);
        page.add(bottomHud, BorderLayout.SOUTH);

        rootCards.add(page, CARD_ARENA);
    }

    private void launchGameArena() {
        if (activeGamePanel != null) {
            activeGamePanel.disposeGame();
            activeGamePanel = null;
        }
        arenaBoardHost.removeAll();
        arenaConnWarnLabel.setVisible(false);

        GameInfo info = DesktopCatalog.byId(selectedGame);
        String oppLabel = isBotMode ? "Bot Raqib" : peerName;
        int myIdx = (isBotMode || isHostRole) ? 0 : 1;

        arenaTitleLabel.setText(info.titleUz);
        arenaSubLabel.setText(isBotMode ? "Bot bilan oʻyin" : ("Wi-Fi • " + oppLabel));
        arenaScoreLabel.setText(p1Score + " : " + p2Score);
        unreadChatCount = 0;

        // Rebuild right chat panel
        JPanel arenaPage = (JPanel) rootCards.getComponent(6);
        if (chatPanel != null) {
            arenaPage.remove(chatPanel);
        }
        chatPanel = new DesktopChatPanel(audio, isBotMode, deviceName, oppLabel, msg -> {
            if (!isBotMode) {
                if (msg.text != null) multiplayer.sendTextChat(msg.text);
                else if (msg.voiceBase64 != null) multiplayer.sendVoiceChat(msg.voiceBase64, msg.voiceDurationMs);
            }
        });
        isChatVisible = !isBotMode && frame.getWidth() >= 900;
        chatPanel.setVisible(isChatVisible);
        arenaPage.add(chatPanel, BorderLayout.EAST);
        updateArenaChatButton();

        SessionContext ctx = new SessionContext(
            isBotMode,
            isHostRole,
            myIdx,
            deviceName,
            oppLabel,
            payload -> { if (!isBotMode) multiplayer.sendGameEvent(payload); },
            winnerIdx -> {
                if (winnerIdx != null) {
                    if (winnerIdx == 0) p1Score++;
                    else if (winnerIdx == 1) p2Score++;
                    arenaScoreLabel.setText(p1Score + " : " + p2Score);
                }
            }
        );

        JPanel gamePanel = createGamePanel(selectedGame, ctx);
        activeGamePanel = (GamePanelContract) gamePanel;
        arenaBoardHost.add(gamePanel, BorderLayout.CENTER);
        arenaBoardHost.revalidate();
        arenaBoardHost.repaint();
        arenaPage.revalidate();
        navigateTo(CARD_ARENA);
    }

    private void toggleChatSidebar(boolean visible) {
        isChatVisible = visible;
        if (chatPanel != null) {
            chatPanel.setVisible(visible);
            if (visible) unreadChatCount = 0;
            updateArenaChatButton();
            chatPanel.getParent().revalidate();
        }
    }

    private void updateArenaChatButton() {
        arenaChatBtn.setText(isChatVisible ? "Chatni yopish" : ("Chat (" + unreadChatCount + ")"));
    }

    private void leaveArena() {
        if (activeGamePanel != null) {
            activeGamePanel.disposeGame();
            activeGamePanel = null;
        }
        audio.stopPlayback(null);
        multiplayer.closeConnection();
        navigateTo(CARD_HOME);
    }

    private JPanel createGamePanel(GameId id, SessionContext ctx) {
        switch (id) {
            case TIC_TAC_TOE: return new DesktopClassicGames.TicTacToePanel(ctx);
            case CONNECT_FOUR: return new DesktopClassicGames.ConnectFourPanel(ctx);
            case CHECKERS: return new DesktopClassicGames.CheckersPanel(ctx);
            case CHESS: return new DesktopClassicGames.ChessPanel(ctx);
            case REVERSI: return new DesktopClassicGames.ReversiPanel(ctx);
            case BATTLESHIP: return new DesktopStrategyGames.BattleshipPanel(ctx);
            case DOTS_AND_BOXES: return new DesktopStrategyGames.DotsAndBoxesPanel(ctx);
            case MANKALA: return new DesktopStrategyGames.MankalaPanel(ctx);
            case GOMOKU: return new DesktopStrategyGames.GomokuPanel(ctx);
            case NIM: return new DesktopStrategyGames.NimPanel(ctx);
            case HEX: return new DesktopPuzzleGames.HexPanel(ctx);
            case DOMINO: return new DesktopPuzzleGames.DominoPanel(ctx);
            case MEMORY_DUEL: return new DesktopPuzzleGames.MemoryDuelPanel(ctx);
            case MINESWEEPER_DUEL: return new DesktopPuzzleGames.MinesweeperDuelPanel(ctx);
            case DICE_DUEL: return new DesktopPuzzleGames.DiceDuelPanel(ctx);
            case AIR_HOCKEY: return new DesktopArcadeGames.AirHockeyPanel(ctx);
            case TABLE_TENNIS: return new DesktopArcadeGames.TableTennisPanel(ctx);
            case FINGER_SOCCER: return new DesktopArcadeGames.FingerSoccerPanel(ctx);
            case ARTILLERY_DUEL: return new DesktopArcadeGames.ArtilleryDuelPanel(ctx);
            case REFLEX_DUEL: return new DesktopArcadeGames.ReflexDuelPanel(ctx);
            default: return new DesktopClassicGames.TicTacToePanel(ctx);
        }
    }

    // ==================== UI HELPERS ====================

    private static JPanel wrapMaxWidth(Container parent, final int maxWidth) {
        JPanel inner = new JPanel();
        inner.setOpaque(false);
        JPanel wrapper = new JPanel(new GridBagLayout()) {
            @Override
            public void doLayout() {
                super.doLayout();
            }
        };
        wrapper.setOpaque(false);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.weightx = 1.0;
        gbc.weighty = 1.0;
        gbc.fill = GridBagConstraints.BOTH;
        gbc.anchor = GridBagConstraints.CENTER;

        JPanel constrained = new JPanel(new BorderLayout()) {
            @Override
            public Dimension getMaximumSize() {
                return new Dimension(maxWidth, Integer.MAX_VALUE);
            }
        };
        constrained.setOpaque(false);
        wrapper.add(Box.createHorizontalGlue(), new GridBagConstraints(0, 0, 1, 1, 0.5, 1.0, GridBagConstraints.CENTER, GridBagConstraints.BOTH, new Insets(0, 0, 0, 0), 0, 0));
        GridBagConstraints mid = new GridBagConstraints(1, 0, 1, 1, 1.0, 1.0, GridBagConstraints.CENTER, GridBagConstraints.BOTH, new Insets(0, 0, 0, 0), 0, 0);
        wrapper.add(inner, mid);
        wrapper.add(Box.createHorizontalGlue(), new GridBagConstraints(2, 0, 1, 1, 0.5, 1.0, GridBagConstraints.CENTER, GridBagConstraints.BOTH, new Insets(0, 0, 0, 0), 0, 0));
        inner.setMaximumSize(new Dimension(maxWidth, Integer.MAX_VALUE));
        parent.add(wrapper, BorderLayout.CENTER);
        return inner;
    }

    private static JPanel createSubpageTopBar(JLabel titleLabel, Runnable onBack) {
        JPanel bar = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        bar.setOpaque(false);
        JButton back = DesktopGameBridge.createStyledButton("Orqaga", DesktopCatalog.TOASTED_PARCHMENT, DesktopCatalog.TEXT_PRIMARY);
        back.addActionListener(e -> onBack.run());
        titleLabel.setFont(DesktopCatalog.outfit(20f, true));
        titleLabel.setForeground(DesktopCatalog.TEXT_PRIMARY);
        bar.add(back);
        bar.add(titleLabel);
        return bar;
    }

    private static JPanel createOptionCard(String title, String subtitle, String badgeText, Color accent, Runnable onClick) {
        JPanel card = new JPanel(new BorderLayout(14, 0)) {
            private boolean hover = false;
            {
                addMouseListener(new MouseAdapter() {
                    @Override public void mouseEntered(MouseEvent e) { hover = true; repaint(); }
                    @Override public void mouseExited(MouseEvent e) { hover = false; repaint(); }
                    @Override public void mouseClicked(MouseEvent e) { onClick.run(); }
                });
            }

            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(DesktopCatalog.CARD_SURFACE);
                g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 20, 20);
                g2.setColor(hover ? accent : DesktopCatalog.SOFT_STONE);
                g2.setStroke(new BasicStroke(hover ? 2f : 1.2f));
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 20, 20);
                g2.dispose();
            }
        };
        card.setOpaque(false);
        card.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        card.setBorder(BorderFactory.createEmptyBorder(16, 18, 16, 18));
        card.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.setMaximumSize(new Dimension(Integer.MAX_VALUE, 96));

        JPanel badge = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(new Color(accent.getRed(), accent.getGreen(), accent.getBlue(), 38));
                g2.fillOval(0, 0, getWidth(), getHeight());
                g2.setColor(accent);
                g2.setFont(DesktopCatalog.mono(12f, true));
                FontMetrics fm = g2.getFontMetrics();
                int tx = (getWidth() - fm.stringWidth(badgeText)) / 2;
                int ty = (getHeight() + fm.getAscent() - fm.getDescent()) / 2;
                g2.drawString(badgeText, tx, ty);
                g2.dispose();
            }
        };
        badge.setOpaque(false);
        badge.setPreferredSize(new Dimension(54, 54));
        card.add(badge, BorderLayout.WEST);

        JPanel txt = new JPanel();
        txt.setOpaque(false);
        txt.setLayout(new BoxLayout(txt, BoxLayout.Y_AXIS));
        JLabel t = new JLabel(title);
        t.setFont(DesktopCatalog.outfit(18f, true));
        t.setForeground(DesktopCatalog.TEXT_PRIMARY);
        JLabel s = new JLabel("<html><body style='width:420px'>" + subtitle + "</body></html>");
        s.setFont(DesktopCatalog.jakarta(13f, false));
        s.setForeground(DesktopCatalog.TEXT_SECONDARY);
        txt.add(t);
        txt.add(Box.createVerticalStrut(4));
        txt.add(s);
        card.add(txt, BorderLayout.CENTER);
        return card;
    }

    private static JPanel createTintedBox(Color fill, Color border) {
        JPanel p = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(fill);
                g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 20, 20);
                g2.setColor(border);
                g2.setStroke(new BasicStroke(1.5f));
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 20, 20);
                g2.dispose();
            }
        };
        p.setOpaque(false);
        p.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
        p.setAlignmentX(Component.LEFT_ALIGNMENT);
        p.setMaximumSize(new Dimension(Integer.MAX_VALUE, 320));
        return p;
    }
}

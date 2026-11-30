package com.dostarena.desktop;

import com.dostarena.desktop.DesktopAudio.RecordedVoice;
import com.dostarena.desktop.DesktopJson.JsonObj;
import com.dostarena.desktop.DesktopNetwork.ChatMessage;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;

public final class DesktopGameBridge {

    public interface GamePanelContract {
        void onIncomingEvent(JsonObj payload);
        void onRematch();
        void disposeGame();
    }

    public static final class SessionContext {
        public final boolean isBotMode;
        public final boolean isHost;
        public final int myPlayerIndex;
        public final String myName;
        public final String opponentName;
        private final java.util.function.Consumer<JsonObj> sendMoveFn;
        private final java.util.function.Consumer<Integer> roundFinishFn;

        public SessionContext(boolean isBotMode, boolean isHost, int myPlayerIndex, String myName,
                              String opponentName, java.util.function.Consumer<JsonObj> sendMoveFn,
                              java.util.function.Consumer<Integer> roundFinishFn) {
            this.isBotMode = isBotMode;
            this.isHost = isHost;
            this.myPlayerIndex = myPlayerIndex;
            this.myName = myName;
            this.opponentName = opponentName;
            this.sendMoveFn = sendMoveFn;
            this.roundFinishFn = roundFinishFn;
        }

        public void sendMove(JsonObj payload) {
            if (!isBotMode && sendMoveFn != null) sendMoveFn.accept(payload);
        }

        public void onRoundFinished(Integer winnerIndex) {
            if (roundFinishFn != null) roundFinishFn.accept(winnerIndex);
        }
    }

    public static JPanel createTurnBanner(JLabel textLabel, JLabel extraLabel) {
        JPanel p = new JPanel(new BorderLayout(10, 0)) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(getBackground());
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 16, 16);
                g2.dispose();
            }
        };
        p.setOpaque(false);
        p.setBackground(DesktopCatalog.TOASTED_PARCHMENT);
        p.setBorder(BorderFactory.createEmptyBorder(10, 16, 10, 16));
        textLabel.setFont(DesktopCatalog.outfit(15f, true));
        textLabel.setForeground(DesktopCatalog.TEXT_PRIMARY);
        extraLabel.setFont(DesktopCatalog.mono(13f, true));
        extraLabel.setForeground(DesktopCatalog.TEXT_SECONDARY);
        p.add(textLabel, BorderLayout.WEST);
        p.add(extraLabel, BorderLayout.EAST);
        return p;
    }

    public static void updateTurnBanner(JPanel banner, JLabel textLabel, JLabel extraLabel,
                                        int turnPlayer, int myIdx, Integer winner, boolean isDraw,
                                        String myName, String oppName, String extra) {
        if (winner != null) {
            textLabel.setText(winner == myIdx ? (myName + " gʻolib boʻldi!") : (oppName + " gʻolib boʻldi!"));
            banner.setBackground(winner == myIdx ? DesktopCatalog.EMERALD_LIGHT : new Color(0xF6, 0xDC, 0xD7));
        } else if (isDraw) {
            textLabel.setText("Durang natija!");
            banner.setBackground(DesktopCatalog.TOASTED_PARCHMENT);
        } else if (turnPlayer == myIdx) {
            textLabel.setText("Sizning navbatingiz (" + myName + ")");
            banner.setBackground(DesktopCatalog.EMERALD_LIGHT);
        } else {
            textLabel.setText("Navbat: " + oppName);
            banner.setBackground(DesktopCatalog.TOASTED_PARCHMENT);
        }
        extraLabel.setText(extra == null ? "" : extra);
        banner.repaint();
    }

    public static JButton createStyledButton(String text, Color bg, Color fg) {
        JButton b = new JButton(text) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                Color fill = isEnabled() ? getBackground() : DesktopCatalog.SOFT_STONE;
                g2.setColor(fill);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 14, 14);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        b.setContentAreaFilled(false);
        b.setBorderPainted(false);
        b.setFocusPainted(false);
        b.setOpaque(false);
        b.setBackground(bg);
        b.setForeground(fg);
        b.setFont(DesktopCatalog.jakarta(14f, true));
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.setBorder(BorderFactory.createEmptyBorder(10, 18, 10, 18));
        return b;
    }

    public static final class DesktopChatPanel extends JPanel {
        private final JPanel listPanel = new JPanel();
        private final JScrollPane scrollPane;
        private final JTextField inputField = new JTextField();
        private final JButton micBtn;
        private final JLabel statusLabel = new JLabel("Matn yozing yoki mikrofonni bosib turing");
        private final JCheckBox autoPlayChk = new JCheckBox("Ovozni avto eshitish", true);
        private final DesktopAudio audio;
        private final boolean isBotMode;
        private final String myName;
        private final java.util.function.Consumer<ChatMessage> onSendMsg;
        private final java.util.List<ChatMessage> messages = new java.util.ArrayList<>();

        public DesktopChatPanel(DesktopAudio audio, boolean isBotMode, String myName, String peerName,
                                java.util.function.Consumer<ChatMessage> onSendMsg) {
            super(new BorderLayout(0, 10));
            this.audio = audio;
            this.isBotMode = isBotMode;
            this.myName = myName;
            this.onSendMsg = onSendMsg;

            setBackground(DesktopCatalog.WARM_IVORY);
            setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 1, 0, 0, DesktopCatalog.SOFT_STONE),
                BorderFactory.createEmptyBorder(14, 14, 14, 14)
            ));
            setPreferredSize(new Dimension(320, 0));

            JPanel header = new JPanel(new BorderLayout(0, 4));
            header.setOpaque(false);
            JLabel title = new JLabel(peerName + " bilan suhbat");
            title.setFont(DesktopCatalog.outfit(17f, true));
            title.setForeground(DesktopCatalog.TEXT_PRIMARY);
            statusLabel.setFont(DesktopCatalog.jakarta(12f, false));
            statusLabel.setForeground(DesktopCatalog.TEXT_SECONDARY);
            autoPlayChk.setOpaque(false);
            autoPlayChk.setFont(DesktopCatalog.jakarta(12f, false));
            header.add(title, BorderLayout.NORTH);
            header.add(statusLabel, BorderLayout.CENTER);
            header.add(autoPlayChk, BorderLayout.SOUTH);
            add(header, BorderLayout.NORTH);

            listPanel.setLayout(new BoxLayout(listPanel, BoxLayout.Y_AXIS));
            listPanel.setBackground(DesktopCatalog.TOASTED_PARCHMENT);
            listPanel.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
            scrollPane = new JScrollPane(listPanel);
            scrollPane.setBorder(BorderFactory.createLineBorder(DesktopCatalog.SOFT_STONE));
            add(scrollPane, BorderLayout.CENTER);

            JPanel bottom = new JPanel(new BorderLayout(6, 0));
            bottom.setOpaque(false);
            inputField.setFont(DesktopCatalog.jakarta(13f, false));
            inputField.addActionListener(e -> sendTextFromInput());

            JButton sendBtn = createStyledButton("Yubor", DesktopCatalog.FOREST_EMERALD, Color.WHITE);
            sendBtn.addActionListener(e -> sendTextFromInput());

            micBtn = createStyledButton("Ovoz", DesktopCatalog.BRUSHED_BRASS, Color.WHITE);
            micBtn.setToolTipText("Ovozli xabar uchun bosib turing");
            micBtn.addMouseListener(new MouseAdapter() {
                @Override
                public void mousePressed(MouseEvent e) {
                    if (audio.startRecording()) {
                        micBtn.setBackground(DesktopCatalog.TERRACOTTA_RED);
                        micBtn.setText("Yozil...");
                        statusLabel.setText("Ovoz yozilmoqda... Qoʻyib yuboring");
                        statusLabel.setForeground(DesktopCatalog.TERRACOTTA_RED);
                    }
                }

                @Override
                public void mouseReleased(MouseEvent e) {
                    RecordedVoice rec = audio.stopRecording();
                    micBtn.setBackground(DesktopCatalog.BRUSHED_BRASS);
                    micBtn.setText("Ovoz");
                    statusLabel.setText("Matn yozing yoki mikrofonni bosib turing");
                    statusLabel.setForeground(DesktopCatalog.TEXT_SECONDARY);
                    if (rec != null) {
                        ChatMessage msg = new ChatMessage(
                            UUID.randomUUID().toString(), myName, true, null, rec.base64Audio, rec.durationMs
                        );
                        addMessage(msg);
                        onSendMsg.accept(msg);
                    }
                }
            });

            JPanel btns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 4, 0));
            btns.setOpaque(false);
            btns.add(sendBtn);
            btns.add(micBtn);
            bottom.add(inputField, BorderLayout.CENTER);
            bottom.add(btns, BorderLayout.EAST);
            add(bottom, BorderLayout.SOUTH);
        }

        private void sendTextFromInput() {
            String t = inputField.getText().trim();
            if (t.isEmpty()) return;
            inputField.setText("");
            ChatMessage msg = new ChatMessage(UUID.randomUUID().toString(), myName, true, t, null, 0L);
            addMessage(msg);
            onSendMsg.accept(msg);
        }

        public void addMessage(ChatMessage msg) {
            messages.add(msg);
            if (!msg.isFromMe && msg.voiceBase64 != null && autoPlayChk.isSelected()) {
                audio.playVoice(msg.id, msg.voiceBase64, this::refreshMessages);
            }
            refreshMessages();
        }

        public void clearMessages() {
            messages.clear();
            refreshMessages();
        }

        private void refreshMessages() {
            listPanel.removeAll();
            for (ChatMessage m : messages) {
                JPanel row = new JPanel(new FlowLayout(m.isFromMe ? FlowLayout.RIGHT : FlowLayout.LEFT, 0, 2));
                row.setOpaque(false);
                JPanel bubble = new JPanel();
                bubble.setLayout(new BoxLayout(bubble, BoxLayout.Y_AXIS));
                bubble.setBackground(m.isFromMe ? DesktopCatalog.EMERALD_LIGHT : DesktopCatalog.CARD_SURFACE);
                bubble.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(DesktopCatalog.SOFT_STONE),
                    BorderFactory.createEmptyBorder(6, 10, 6, 10)
                ));
                JLabel senderLbl = new JLabel(m.senderName);
                senderLbl.setFont(DesktopCatalog.jakarta(11f, true));
                senderLbl.setForeground(DesktopCatalog.TEXT_SECONDARY);
                bubble.add(senderLbl);
                bubble.add(Box.createVerticalStrut(2));

                if (m.text != null) {
                    JLabel txt = new JLabel("<html><body style='width:180px'>" + escapeHtml(m.text) + "</body></html>");
                    txt.setFont(DesktopCatalog.jakarta(13f, false));
                    txt.setForeground(DesktopCatalog.TEXT_PRIMARY);
                    bubble.add(txt);
                } else if (m.voiceBase64 != null) {
                    double secs = Math.max(0.5, m.voiceDurationMs / 1000.0);
                    boolean playing = m.id.equals(audio.getPlayingMessageId());
                    String label = (playing ? "Toʻxtatish " : "Eshitish ") + String.format(Locale.US, "%.1f s", secs);
                    JButton playBtn = createStyledButton(label, DesktopCatalog.FOREST_EMERALD, Color.WHITE);
                    playBtn.addActionListener(e -> audio.playVoice(m.id, m.voiceBase64, this::refreshMessages));
                    bubble.add(playBtn);
                }
                row.add(bubble);
                listPanel.add(row);
            }
            listPanel.revalidate();
            listPanel.repaint();
            SwingUtilities.invokeLater(() ->
                scrollPane.getVerticalScrollBar().setValue(scrollPane.getVerticalScrollBar().getMaximum())
            );
        }

        private static String escapeHtml(String s) {
            return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
        }
    }
}

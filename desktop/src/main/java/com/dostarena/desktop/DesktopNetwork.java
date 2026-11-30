package com.dostarena.desktop;

import com.dostarena.desktop.DesktopCatalog.GameId;
import com.dostarena.desktop.DesktopJson.JsonObj;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.NetworkInterface;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.Enumeration;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;
import javax.swing.SwingUtilities;

public final class DesktopNetwork {

    public static final int PORT = 45678;

    public static final class HotspotStatus {
        public final boolean isHotspotOn;
        public final String hotspotIp;
        public final String wifiClientIp;
        public final String suggestedGatewayIp;

        public HotspotStatus(boolean isHotspotOn, String hotspotIp, String wifiClientIp, String suggestedGatewayIp) {
            this.isHotspotOn = isHotspotOn;
            this.hotspotIp = hotspotIp;
            this.wifiClientIp = wifiClientIp;
            this.suggestedGatewayIp = suggestedGatewayIp;
        }
    }

    public static HotspotStatus inspectHotspotStatus() {
        String hotspotIp = null;
        String wifiClientIp = null;
        boolean hostedRunning = checkWindowsHostedNetworkRunning();

        try {
            Enumeration<NetworkInterface> ifaces = NetworkInterface.getNetworkInterfaces();
            if (ifaces != null) {
                for (NetworkInterface iface : Collections.list(ifaces)) {
                    if (!iface.isUp() || iface.isLoopback() || iface.isVirtual()) continue;
                    String display = (iface.getDisplayName() + " " + iface.getName()).toLowerCase();
                    if (display.contains("vmware") || display.contains("virtualbox") || display.contains("hyper-v")) {
                        continue;
                    }
                    for (InetAddress addr : Collections.list(iface.getInetAddresses())) {
                        if (!(addr instanceof Inet4Address)) continue;
                        String ip = addr.getHostAddress();
                        if ("127.0.0.1".equals(ip) || ip.startsWith("169.254.")) continue;

                        boolean isAp = display.contains("virtual")
                            || display.contains("hosted")
                            || display.contains("wi-fi direct")
                            || display.contains("local area connection*")
                            || display.contains("ap0")
                            || ip.startsWith("192.168.137.")
                            || ip.startsWith("192.168.43.")
                            || (ip.startsWith("192.168.") && ip.endsWith(".1"));

                        if (isAp) {
                            if (hotspotIp == null) hotspotIp = ip;
                        } else if (wifiClientIp == null) {
                            wifiClientIp = ip;
                        }
                    }
                }
            }
        } catch (Exception ignored) {
        }

        boolean isOn = (hotspotIp != null) || (hostedRunning && wifiClientIp != null);
        if (isOn && hotspotIp == null) hotspotIp = wifiClientIp;
        String gateway = detectDefaultGateway(wifiClientIp);
        return new HotspotStatus(isOn, hotspotIp, wifiClientIp, gateway);
    }

    private static boolean checkWindowsHostedNetworkRunning() {
        String os = System.getProperty("os.name", "").toLowerCase();
        if (!os.contains("win")) return false;
        try {
            Process p = new ProcessBuilder("netsh", "wlan", "show", "hostednetwork")
                .redirectErrorStream(true).start();
            try (BufferedReader br = new BufferedReader(new InputStreamReader(p.getInputStream()))) {
                String line;
                while ((line = br.readLine()) != null) {
                    String l = line.toLowerCase();
                    if (l.contains("status") && l.contains("started")) return true;
                }
            }
        } catch (Exception ignored) {
        }
        return false;
    }

    private static String detectDefaultGateway(String localIp) {
        String os = System.getProperty("os.name", "").toLowerCase();
        if (os.contains("win")) {
            try {
                Process p = new ProcessBuilder("ipconfig").redirectErrorStream(true).start();
                try (BufferedReader br = new BufferedReader(new InputStreamReader(p.getInputStream()))) {
                    String line;
                    while ((line = br.readLine()) != null) {
                        String l = line.toLowerCase();
                        if (l.contains("default gateway")) {
                            int colon = line.indexOf(':');
                            if (colon >= 0) {
                                String gw = line.substring(colon + 1).trim();
                                if (gw.matches("\\d+\\.\\d+\\.\\d+\\.\\d+")) {
                                    return gw;
                                }
                            }
                        }
                    }
                }
            } catch (Exception ignored) {
            }
        }
        if (localIp != null && localIp.startsWith("192.168.43.")) return "192.168.43.1";
        if (localIp != null && localIp.startsWith("192.168.137.")) return "192.168.137.1";
        return null;
    }

    public static void openWindowsNetworkSettings() {
        String os = System.getProperty("os.name", "").toLowerCase();
        if (os.contains("win")) {
            try {
                new ProcessBuilder("netsh", "wlan", "start", "hostednetwork").start();
            } catch (Exception ignored) {
            }
            try {
                new ProcessBuilder("control", "ncpa.cpl").start();
            } catch (Exception ignored) {
            }
        }
    }

    public enum ConnPhase {
        IDLE,
        LISTENING,
        CLIENT_CONNECTED,
        SEARCHING,
        CONNECTED_WAITING_HOST,
        IN_GAME,
        ERROR
    }

    public static final class ChatMessage {
        public final String id;
        public final String senderName;
        public final boolean isFromMe;
        public final String text;
        public final String voiceBase64;
        public final long voiceDurationMs;

        public ChatMessage(String id, String senderName, boolean isFromMe, String text, String voiceBase64, long voiceDurationMs) {
            this.id = id;
            this.senderName = senderName;
            this.isFromMe = isFromMe;
            this.text = text;
            this.voiceBase64 = voiceBase64;
            this.voiceDurationMs = voiceDurationMs;
        }
    }

    public interface Listener {
        void onConnectionState(ConnPhase phase, String ip, String peerName, String errorMsg, boolean isHost);
        void onStartGame(GameId gameId, boolean isHost);
        void onGameEvent(JsonObj payload);
        void onRematch();
        void onChatMessage(ChatMessage msg);
    }

    public static final class DesktopMultiplayerManager {
        private final CopyOnWriteArrayList<Listener> listeners = new CopyOnWriteArrayList<>();
        private final Object writeLock = new Object();

        private volatile ServerSocket serverSocket;
        private volatile Socket activeSocket;
        private volatile BufferedWriter writer;
        private volatile Thread workerThread;

        private volatile ConnPhase phase = ConnPhase.IDLE;
        private volatile String localName = "Kompyuter";
        private volatile String peerName = "Telefon";
        private volatile boolean isHostRole = false;
        private volatile String activeIp = "";

        public void addListener(Listener l) { listeners.add(l); }
        public void removeListener(Listener l) { listeners.remove(l); }
        public String getPeerName() { return peerName; }
        public ConnPhase getPhase() { return phase; }

        private void emitState(ConnPhase p, String ip, String peer, String err, boolean host) {
            phase = p;
            SwingUtilities.invokeLater(() -> {
                for (Listener l : listeners) l.onConnectionState(p, ip, peer, err, host);
            });
        }

        public void startHosting(String ip, String hostName, GameId gameId) {
            closeConnection();
            localName = hostName;
            isHostRole = true;
            activeIp = ip;
            emitState(ConnPhase.LISTENING, ip, peerName, null, true);

            workerThread = new Thread(() -> {
                try {
                    ServerSocket ss = new ServerSocket();
                    ss.setReuseAddress(true);
                    ss.bind(new InetSocketAddress(PORT));
                    serverSocket = ss;
                    Socket client = ss.accept();
                    activeSocket = client;
                    client.setTcpNoDelay(true);
                    setupAndRead(client, gameId, true);
                } catch (Exception e) {
                    if (phase != ConnPhase.IDLE) {
                        emitState(ConnPhase.ERROR, activeIp, peerName, "Server xatoligi: ulanish uzildi", true);
                    }
                }
            }, "DostHostThread");
            workerThread.setDaemon(true);
            workerThread.start();
        }

        public void connectToHost(String targetIp, String clientName, GameId gameId) {
            closeConnection();
            localName = clientName;
            isHostRole = false;
            String cleanIp = targetIp.trim();
            activeIp = cleanIp;
            emitState(ConnPhase.SEARCHING, cleanIp, peerName, null, false);

            workerThread = new Thread(() -> {
                try {
                    Socket sock = new Socket();
                    sock.connect(new InetSocketAddress(cleanIp, PORT), 6000);
                    sock.setTcpNoDelay(true);
                    activeSocket = sock;
                    writer = new BufferedWriter(new OutputStreamWriter(sock.getOutputStream(), StandardCharsets.UTF_8));

                    JsonObj hello = new JsonObj()
                        .put("type", "HELLO")
                        .put("name", clientName)
                        .put("gameId", gameId.name());
                    sendRaw(hello);
                    setupAndRead(sock, gameId, false);
                } catch (Exception e) {
                    emitState(ConnPhase.ERROR, cleanIp, peerName,
                        "Ulanib boʻlmadi. IP manzilni va Hotspot yoqilganini tekshiring.", false);
                }
            }, "DostClientThread");
            workerThread.setDaemon(true);
            workerThread.start();
        }

        private void setupAndRead(Socket sock, GameId expectedGameId, boolean isHost) throws Exception {
            if (writer == null) {
                writer = new BufferedWriter(new OutputStreamWriter(sock.getOutputStream(), StandardCharsets.UTF_8));
            }
            BufferedReader reader = new BufferedReader(new InputStreamReader(sock.getInputStream(), StandardCharsets.UTF_8));

            String line;
            while ((line = reader.readLine()) != null) {
                if (line.trim().isEmpty()) continue;
                JsonObj obj;
                try {
                    obj = DesktopJson.parseObject(line);
                } catch (Exception ex) {
                    continue;
                }
                String type = obj.optString("type", "");
                switch (type) {
                    case "HELLO": {
                        peerName = obj.optString("name", "Mehmon");
                        JsonObj welcome = new JsonObj()
                            .put("type", "WELCOME")
                            .put("name", localName)
                            .put("gameId", expectedGameId.name());
                        sendRaw(welcome);
                        emitState(ConnPhase.CLIENT_CONNECTED, activeIp, peerName, null, true);
                        break;
                    }
                    case "WELCOME": {
                        peerName = obj.optString("name", "Host");
                        emitState(ConnPhase.CONNECTED_WAITING_HOST, activeIp, peerName, null, false);
                        break;
                    }
                    case "START_GAME": {
                        String gName = obj.optString("gameId", expectedGameId.name());
                        GameId parsed = expectedGameId;
                        try { parsed = GameId.valueOf(gName); } catch (Exception ignored) {}
                        final GameId finalGame = parsed;
                        emitState(ConnPhase.IN_GAME, activeIp, peerName, null, isHost);
                        SwingUtilities.invokeLater(() -> {
                            for (Listener l : listeners) l.onStartGame(finalGame, isHost);
                        });
                        break;
                    }
                    case "GAME_EVENT": {
                        JsonObj payload = obj.optJSONObject("payload");
                        if (payload != null) {
                            SwingUtilities.invokeLater(() -> {
                                for (Listener l : listeners) l.onGameEvent(payload);
                            });
                        }
                        break;
                    }
                    case "REMATCH": {
                        SwingUtilities.invokeLater(() -> {
                            for (Listener l : listeners) l.onRematch();
                        });
                        break;
                    }
                    case "CHAT_TEXT": {
                        String sender = obj.optString("sender", peerName);
                        String text = obj.optString("text", "");
                        if (!text.isEmpty()) {
                            ChatMessage m = new ChatMessage(UUID.randomUUID().toString(), sender, false, text, null, 0L);
                            SwingUtilities.invokeLater(() -> {
                                for (Listener l : listeners) l.onChatMessage(m);
                            });
                        }
                        break;
                    }
                    case "CHAT_VOICE": {
                        String sender = obj.optString("sender", peerName);
                        String audio = obj.optString("audio", "");
                        long dur = obj.optLong("durationMs", 1000L);
                        if (!audio.isEmpty()) {
                            ChatMessage m = new ChatMessage(UUID.randomUUID().toString(), sender, false, null, audio, dur);
                            SwingUtilities.invokeLater(() -> {
                                for (Listener l : listeners) l.onChatMessage(m);
                            });
                        }
                        break;
                    }
                }
            }
            if (phase != ConnPhase.IDLE) {
                emitState(ConnPhase.ERROR, activeIp, peerName, "Ikkinchi qurilma bilan aloqa uzildi.", isHost);
            }
        }

        public void hostLaunchGame(GameId gameId) {
            emitState(ConnPhase.IN_GAME, activeIp, peerName, null, true);
            JsonObj msg = new JsonObj().put("type", "START_GAME").put("gameId", gameId.name());
            sendAsync(msg);
            SwingUtilities.invokeLater(() -> {
                for (Listener l : listeners) l.onStartGame(gameId, true);
            });
        }

        public void sendGameEvent(JsonObj payload) {
            sendAsync(new JsonObj().put("type", "GAME_EVENT").put("payload", payload));
        }

        public void sendRematch() {
            sendAsync(new JsonObj().put("type", "REMATCH"));
        }

        public void sendTextChat(String text) {
            sendAsync(new JsonObj().put("type", "CHAT_TEXT").put("sender", localName).put("text", text));
        }

        public void sendVoiceChat(String base64Audio, long durationMs) {
            sendAsync(new JsonObj()
                .put("type", "CHAT_VOICE")
                .put("sender", localName)
                .put("durationMs", durationMs)
                .put("audio", base64Audio));
        }

        private void sendAsync(JsonObj obj) {
            Thread t = new Thread(() -> sendRaw(obj), "DostSend");
            t.setDaemon(true);
            t.start();
        }

        private void sendRaw(JsonObj obj) {
            try {
                synchronized (writeLock) {
                    if (writer == null) return;
                    writer.write(obj.toString());
                    writer.write('\n');
                    writer.flush();
                }
            } catch (Exception ignored) {
            }
        }

        public void closeConnection() {
            phase = ConnPhase.IDLE;
            try { if (writer != null) writer.close(); } catch (Exception ignored) {}
            writer = null;
            try { if (activeSocket != null) activeSocket.close(); } catch (Exception ignored) {}
            activeSocket = null;
            try { if (serverSocket != null) serverSocket.close(); } catch (Exception ignored) {}
            serverSocket = null;
        }
    }
}

package com.dostarena.desktop;

import com.dostarena.desktop.DesktopCatalog.GameId;
import com.dostarena.desktop.DesktopJson.JsonArr;
import com.dostarena.desktop.DesktopJson.JsonObj;
import com.dostarena.desktop.DesktopNetwork.ChatMessage;
import com.dostarena.desktop.DesktopNetwork.ConnPhase;
import com.dostarena.desktop.DesktopNetwork.DesktopMultiplayerManager;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.Assert;
import org.junit.Test;

public class DesktopProtocolTest {

    @Test
    public void catalogContainsAll20Games() {
        Assert.assertEquals(20, DesktopCatalog.ALL_GAMES.size());
        Assert.assertEquals(20, GameId.values().length);
        for (GameId id : GameId.values()) {
            Assert.assertEquals(id, DesktopCatalog.byId(id).id);
        }
    }

    @Test
    public void jsonRoundTripPreservesUzbekAndNestedPayloads() {
        JsonObj payload = new JsonObj()
            .put("type", "MOVE")
            .put("row", 2)
            .put("col", 4)
            .put("valid", true)
            .put("cells", new JsonArr().put(1).put(0).put(2));

        JsonObj packet = new JsonObj()
            .put("type", "GAME_EVENT")
            .put("sender", "Oʻyinchi PC")
            .put("payload", payload);

        JsonObj decoded = DesktopJson.parseObject(packet.toString());
        Assert.assertEquals("GAME_EVENT", decoded.optString("type", ""));
        Assert.assertEquals("Oʻyinchi PC", decoded.optString("sender", ""));
        JsonObj decPayload = decoded.optJSONObject("payload");
        Assert.assertNotNull(decPayload);
        Assert.assertEquals(2, decPayload.getInt("row"));
        Assert.assertEquals(4, decPayload.getInt("col"));
        Assert.assertTrue(decPayload.getBoolean("valid"));
        Assert.assertEquals(3, decPayload.getJSONArray("cells").length());
        Assert.assertEquals(2, decPayload.getJSONArray("cells").getInt(2));
    }

    @Test
    public void hostAndClientLoopbackHandshakeAndEventsWork() throws Exception {
        DesktopMultiplayerManager host = new DesktopMultiplayerManager();
        DesktopMultiplayerManager client = new DesktopMultiplayerManager();

        CountDownLatch hostConnected = new CountDownLatch(1);
        CountDownLatch clientStarted = new CountDownLatch(1);
        CountDownLatch eventReceived = new CountDownLatch(1);
        CountDownLatch chatReceived = new CountDownLatch(1);
        AtomicReference<JsonObj> rxEvent = new AtomicReference<>();
        AtomicReference<ChatMessage> rxChat = new AtomicReference<>();

        host.addListener(new DesktopNetwork.Listener() {
            @Override
            public void onConnectionState(ConnPhase phase, String ip, String peerName, String errorMsg, boolean isHost) {
                if (phase == ConnPhase.CLIENT_CONNECTED) hostConnected.countDown();
            }

            @Override public void onStartGame(GameId gameId, boolean isHost) {}
            @Override public void onGameEvent(JsonObj payload) {
                rxEvent.set(payload);
                eventReceived.countDown();
            }
            @Override public void onRematch() {}
            @Override public void onChatMessage(ChatMessage msg) {
                rxChat.set(msg);
                chatReceived.countDown();
            }
        });

        client.addListener(new DesktopNetwork.Listener() {
            @Override public void onConnectionState(ConnPhase phase, String ip, String peerName, String errorMsg, boolean isHost) {}
            @Override public void onStartGame(GameId gameId, boolean isHost) {
                clientStarted.countDown();
            }
            @Override public void onGameEvent(JsonObj payload) {}
            @Override public void onRematch() {}
            @Override public void onChatMessage(ChatMessage msg) {}
        });

        try {
            host.startHosting("127.0.0.1", "Kompyuter Host", GameId.CHESS);
            Thread.sleep(150);
            client.connectToHost("127.0.0.1", "Telefon Client", GameId.CHESS);

            Assert.assertTrue("Host did not detect client", hostConnected.await(5, TimeUnit.SECONDS));
            Assert.assertEquals("Telefon Client", host.getPeerName());

            host.hostLaunchGame(GameId.CHESS);
            Assert.assertTrue("Client did not receive START_GAME", clientStarted.await(5, TimeUnit.SECONDS));

            client.sendGameEvent(new JsonObj().put("fr", 6).put("fc", 4).put("tr", 4).put("tc", 4));
            Assert.assertTrue("Host did not receive GAME_EVENT", eventReceived.await(5, TimeUnit.SECONDS));
            Assert.assertEquals(6, rxEvent.get().getInt("fr"));

            client.sendTextChat("Salom kompyuter!");
            Assert.assertTrue("Host did not receive CHAT_TEXT", chatReceived.await(5, TimeUnit.SECONDS));
            Assert.assertEquals("Salom kompyuter!", rxChat.get().text);
        } finally {
            client.closeConnection();
            host.closeConnection();
        }
    }
}

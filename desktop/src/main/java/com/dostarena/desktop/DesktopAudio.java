package com.dostarena.desktop;

import java.io.ByteArrayOutputStream;
import java.util.Base64;
import java.util.concurrent.atomic.AtomicBoolean;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.DataLine;
import javax.sound.sampled.SourceDataLine;
import javax.sound.sampled.TargetDataLine;
import javax.swing.SwingUtilities;

/**
 * 16kHz 16-bit mono signed little-endian PCM recorder and player —
 * byte-for-byte compatible with Android VoiceRecorderPlayer.kt.
 */
public final class DesktopAudio {

    private static final AudioFormat FORMAT = new AudioFormat(16000f, 16, 1, true, false);
    private static final long MAX_RECORD_MS = 15000L;

    public static final class RecordedVoice {
        public final String base64Audio;
        public final long durationMs;
        public RecordedVoice(String base64Audio, long durationMs) {
            this.base64Audio = base64Audio;
            this.durationMs = durationMs;
        }
    }

    private final AtomicBoolean recording = new AtomicBoolean(false);
    private TargetDataLine targetLine;
    private ByteArrayOutputStream recordBuffer;
    private long startMs;
    private Thread recordThread;

    private volatile String playingMessageId = null;
    private SourceDataLine activePlayLine = null;
    private Thread playThread = null;

    public boolean isRecording() {
        return recording.get();
    }

    public String getPlayingMessageId() {
        return playingMessageId;
    }

    public boolean startRecording() {
        if (recording.get()) return false;
        try {
            DataLine.Info info = new DataLine.Info(TargetDataLine.class, FORMAT);
            if (!AudioSystem.isLineSupported(info)) return false;
            targetLine = (TargetDataLine) AudioSystem.getLine(info);
            targetLine.open(FORMAT);
            targetLine.start();
            recordBuffer = new ByteArrayOutputStream();
            startMs = System.currentTimeMillis();
            recording.set(true);

            recordThread = new Thread(() -> {
                byte[] buf = new byte[4096];
                while (recording.get()) {
                    int read = targetLine.read(buf, 0, buf.length);
                    if (read > 0) {
                        synchronized (recordBuffer) {
                            recordBuffer.write(buf, 0, read);
                        }
                    }
                    if (System.currentTimeMillis() - startMs >= MAX_RECORD_MS) {
                        recording.set(false);
                        break;
                    }
                }
            }, "DesktopVoiceRecorder");
            recordThread.setDaemon(true);
            recordThread.start();
            return true;
        } catch (Exception e) {
            recording.set(false);
            return false;
        }
    }

    public RecordedVoice stopRecording() {
        if (!recording.getAndSet(false) && targetLine == null) return null;
        try {
            if (targetLine != null) {
                targetLine.stop();
                targetLine.close();
            }
        } catch (Exception ignored) {
        }
        targetLine = null;
        long duration = Math.max(300L, System.currentTimeMillis() - startMs);
        byte[] bytes;
        if (recordBuffer == null) return null;
        synchronized (recordBuffer) {
            bytes = recordBuffer.toByteArray();
        }
        if (bytes.length < 1600) return null;
        String b64 = Base64.getEncoder().encodeToString(bytes);
        return new RecordedVoice(b64, duration);
    }

    public void playVoice(String messageId, String base64Audio, Runnable onStateChanged) {
        if (messageId.equals(playingMessageId)) {
            stopPlayback(onStateChanged);
            return;
        }
        stopPlayback(null);
        playingMessageId = messageId;
        if (onStateChanged != null) SwingUtilities.invokeLater(onStateChanged);

        playThread = new Thread(() -> {
            try {
                byte[] pcm = Base64.getDecoder().decode(base64Audio);
                DataLine.Info info = new DataLine.Info(SourceDataLine.class, FORMAT);
                SourceDataLine line = (SourceDataLine) AudioSystem.getLine(info);
                activePlayLine = line;
                line.open(FORMAT);
                line.start();
                int offset = 0;
                while (offset < pcm.length && messageId.equals(playingMessageId)) {
                    int len = Math.min(4096, pcm.length - offset);
                    int written = line.write(pcm, offset, len);
                    if (written <= 0) break;
                    offset += written;
                }
                line.drain();
                line.stop();
                line.close();
            } catch (Exception ignored) {
            } finally {
                activePlayLine = null;
                if (messageId.equals(playingMessageId)) {
                    playingMessageId = null;
                    if (onStateChanged != null) SwingUtilities.invokeLater(onStateChanged);
                }
            }
        }, "DesktopVoicePlayer");
        playThread.setDaemon(true);
        playThread.start();
    }

    public void stopPlayback(Runnable onStateChanged) {
        playingMessageId = null;
        try {
            if (activePlayLine != null) {
                activePlayLine.stop();
                activePlayLine.close();
            }
        } catch (Exception ignored) {
        }
        activePlayLine = null;
        if (onStateChanged != null) SwingUtilities.invokeLater(onStateChanged);
    }
}

package com.group_finity.mascot.stream;

import com.group_finity.mascot.brain.CompanionEventBus;
import com.group_finity.mascot.settings.RuntimeSettings;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.net.ssl.SSLSocket;
import javax.net.ssl.SSLSocketFactory;

/**
 * Streamer mode: reads a public Twitch channel's chat anonymously (read-only, no login, no token)
 * and turns viewer commands into companion actions with per-command and per-viewer cooldowns.
 * Commands: !jump !wave !sit !cheer !sleep !battle (battle only if enabled by the streamer).
 */
public final class StreamService {
    private static final Logger log = Logger.getLogger(StreamService.class.getName());
    private static final String HOST = "irc.chat.twitch.tv";
    private static final int PORT = 6697;
    private static volatile Thread thread;
    private static volatile SSLSocket socket;
    private static volatile boolean running;
    private static volatile String status = "";
    private static final Map<String, Long> commandCooldown = new ConcurrentHashMap<>();
    private static final Map<String, Long> viewerCooldown = new ConcurrentHashMap<>();

    private StreamService() { }

    public static boolean running() { return running; }
    public static String status() { return status; }

    public static synchronized void start(String channel, Consumer<String> onStatus) {
        stop();
        String name = channel == null ? "" : channel.strip().toLowerCase(Locale.ROOT).replace("#", "");
        if (!name.matches("[a-z0-9_]{3,25}")) { report(onStatus, "Invalid channel name"); return; }
        running = true;
        thread = new Thread(() -> loop(name, onStatus), "ShinobiMate Twitch chat");
        thread.setDaemon(true);
        thread.start();
    }

    public static synchronized void stop() {
        running = false;
        try { if (socket != null) socket.close(); } catch (Exception ignored) { }
        socket = null;
        thread = null;
        status = "";
    }

    private static void loop(String channel, Consumer<String> onStatus) {
        int backoff = 2;
        while (running) {
            try (SSLSocket s = (SSLSocket) SSLSocketFactory.getDefault().createSocket()) {
                socket = s;
                s.connect(new InetSocketAddress(HOST, PORT), 10_000);
                s.setSoTimeout(6 * 60_000);
                Writer out = new OutputStreamWriter(s.getOutputStream(), StandardCharsets.UTF_8);
                BufferedReader in = new BufferedReader(new InputStreamReader(s.getInputStream(), StandardCharsets.UTF_8));
                int anon = 10000 + (int) (Math.random() * 89999);
                out.write("NICK justinfan" + anon + "\r\n");
                out.write("JOIN #" + channel + "\r\n");
                out.flush();
                report(onStatus, com.group_finity.mascot.ui.Theme.t("متصل بدردشة #", "Connected to #") + channel);
                backoff = 2;
                String line;
                while (running && (line = in.readLine()) != null) {
                    if (line.length() > 4096) continue;
                    if (line.startsWith("PING")) { out.write("PONG" + line.substring(4) + "\r\n"); out.flush(); continue; }
                    handle(line);
                }
            } catch (Exception ex) {
                if (!running) break;
                log.log(Level.INFO, "Twitch chat disconnected; retrying", ex);
                report(onStatus, com.group_finity.mascot.ui.Theme.t("انقطع الاتصال، إعادة المحاولة…", "Disconnected, retrying…"));
            }
            try { Thread.sleep(backoff * 1000L); } catch (InterruptedException e) { return; }
            backoff = Math.min(60, backoff * 2);
        }
    }

    /** ":viewer!viewer@viewer.tmi.twitch.tv PRIVMSG #channel :!jump" */
    static void handle(String line) {
        int privmsg = line.indexOf(" PRIVMSG #");
        if (!line.startsWith(":") || privmsg < 0) return;
        String viewer = line.substring(1, Math.max(1, line.indexOf('!'))).toLowerCase(Locale.ROOT);
        int textStart = line.indexOf(" :", privmsg);
        if (textStart < 0) return;
        String text = line.substring(textStart + 2).strip().toLowerCase(Locale.ROOT);
        if (!text.startsWith("!")) return;
        String command = text.split("\\s+")[0];
        CompanionEventBus.Action action = switch (command) {
            case "!jump" -> CompanionEventBus.Action.JUMP;
            case "!wave", "!hi" -> CompanionEventBus.Action.WAVE;
            case "!sit" -> CompanionEventBus.Action.SIT;
            case "!cheer", "!hype" -> CompanionEventBus.Action.CHEER;
            case "!sleep" -> CompanionEventBus.Action.SLEEP;
            case "!battle" -> RuntimeSettings.flag("StreamAllowBattle", false) ? CompanionEventBus.Action.BATTLE : null;
            default -> null;
        };
        if (action == null) return;
        long now = System.currentTimeMillis();
        long commandGap = (long) RuntimeSettings.number("StreamCommandCooldownSeconds", 10, 2, 600) * 1000L;
        long viewerGap = (long) RuntimeSettings.number("StreamViewerCooldownSeconds", 30, 5, 3600) * 1000L;
        if (action == CompanionEventBus.Action.BATTLE) commandGap = Math.max(commandGap, 120_000L);
        if (now - commandCooldown.getOrDefault(command, 0L) < commandGap) return;
        if (now - viewerCooldown.getOrDefault(viewer, 0L) < viewerGap) return;
        commandCooldown.put(command, now);
        viewerCooldown.put(viewer, now);
        if (viewerCooldown.size() > 5000) viewerCooldown.clear();
        CompanionEventBus.act(action, null);
        if (RuntimeSettings.flag("StreamShowNames", true)) {
            String safe = viewer.replaceAll("[^a-z0-9_]", "");
            CompanionEventBus.post(safe + " → " + command, CompanionEventBus.Priority.LOW, 2500, null, null, null, false);
        }
    }

    private static void report(Consumer<String> onStatus, String text) {
        status = text;
        if (onStatus != null) javax.swing.SwingUtilities.invokeLater(() -> onStatus.accept(text));
    }
}

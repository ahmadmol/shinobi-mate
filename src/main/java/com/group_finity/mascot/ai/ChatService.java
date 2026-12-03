package com.group_finity.mascot.ai;

import com.group_finity.mascot.brain.CompanionEventBus;
import com.group_finity.mascot.settings.RuntimeSettings;
import com.group_finity.mascot.ui.Theme;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Optional conversation with a companion. Off until the user enables it and picks a provider.
 * Settings: AiEnabled, AiProvider (claude | ollama | openai), AiModel, AiBaseUrl, AiMemory.
 * The API key is kept by SecretStore (DPAPI on Windows).
 */
public final class ChatService {
    public record Result(String text, String sentTo, boolean error) { }

    private static final Logger log = Logger.getLogger(ChatService.class.getName());
    private static final int HISTORY_TURNS = 12;
    private static final int MAX_PER_HOUR = 60;
    private static final long MIN_GAP_MS = 2000;
    private static final ExecutorService worker = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "ShinobiMate chat");
        t.setDaemon(true);
        return t;
    });
    private static final Map<String, List<ChatProvider.Turn>> histories = new ConcurrentHashMap<>();
    private static final Deque<Long> sent = new ArrayDeque<>();
    private static long lastSend;

    private ChatService() { }

    public static boolean enabled() { return RuntimeSettings.flag("AiEnabled", false); }

    public static ChatProvider provider() {
        String kind = RuntimeSettings.text("AiProvider", "ollama");
        String model = RuntimeSettings.text("AiModel", "");
        return switch (kind) {
            case "claude" -> {
                String key = SecretStore.load();
                if (key.isBlank()) throw new IllegalStateException(Theme.t("أضف مفتاح Anthropic API في إعدادات المحادثة.", "Add your Anthropic API key in chat settings."));
                yield new ClaudeProvider(key, model.isBlank() ? ClaudeProvider.DEFAULT_MODEL : model);
            }
            case "openai" -> new OpenAiCompatibleProvider(RuntimeSettings.text("AiBaseUrl", ""), SecretStore.load(), model);
            default -> new OpenAiCompatibleProvider(OpenAiCompatibleProvider.OLLAMA_URL, "", model.isBlank() ? "llama3.1" : model);
        };
    }

    public static List<ChatProvider.Turn> history(String pack) { return List.copyOf(histories.getOrDefault(pack, List.of())); }

    public static void clearHistory(String pack) { histories.remove(pack); }

    /** Sends a message on a background thread; the reply goes to the companion's bubble and to the callback (EDT). */
    public static void send(String pack, String text, Consumer<Result> onReply) {
        String message = text == null ? "" : text.strip();
        if (message.isEmpty()) return;
        if (message.length() > 2000) message = message.substring(0, 2000);
        if (!enabled()) { deliver(onReply, new Result(Theme.t("المحادثة متوقفة. فعّلها من الإعدادات.", "Chat is off. Enable it in settings."), "", true)); return; }
        String limited = rateLimit();
        if (limited != null) { deliver(onReply, new Result(limited, "", true)); return; }
        final String userText = message;
        worker.submit(() -> {
            List<ChatProvider.Turn> history = histories.computeIfAbsent(pack, p -> java.util.Collections.synchronizedList(new ArrayList<>()));
            history.add(new ChatProvider.Turn("user", userText));
            trim(history);
            try {
                ChatProvider provider = provider();
                Persona persona = Persona.load(pack);
                ChatProvider.Reply reply = provider.chat(persona.systemPrompt(ChatMemory.facts(pack)), List.copyOf(history), (name, input) -> execute(pack, name, input));
                String answer = reply.text().isBlank() ? "👍" : reply.text();
                history.add(new ChatProvider.Turn("assistant", answer));
                trim(history);
                CompanionEventBus.post(answer, CompanionEventBus.Priority.HIGH, CompanionEventBus.defaultDuration(answer), pack, null, null, false);
                deliver(onReply, new Result(answer, reply.sentTo(), false));
            } catch (Exception ex) {
                log.log(Level.WARNING, "Chat failed", ex);
                history.remove(history.size() - 1);
                deliver(onReply, new Result(friendly(ex), "", true));
            }
        });
    }

    private static void trim(List<ChatProvider.Turn> history) {
        while (history.size() > HISTORY_TURNS) history.remove(0);
        // Conversations must start with a user turn.
        while (!history.isEmpty() && !"user".equals(history.get(0).role())) history.remove(0);
    }

    private static synchronized String rateLimit() {
        long now = System.currentTimeMillis();
        if (now - lastSend < MIN_GAP_MS) return Theme.t("مهلًا قليلًا… ما زلت أفكر 😅", "One moment… still thinking 😅");
        while (!sent.isEmpty() && now - sent.peekFirst() > 3_600_000L) sent.pollFirst();
        if (sent.size() >= MAX_PER_HOUR) return Theme.t("تحدثنا كثيرًا هذه الساعة! لنأخذ استراحة قصيرة.", "We've chatted a lot this hour! Let's take a short break.");
        sent.addLast(now);
        lastSend = now;
        return null;
    }

    static String execute(String pack, String name, Map<String, Object> input) {
        switch (name) {
            case "companion_action" -> {
                String action = String.valueOf(input.getOrDefault("action", ""));
                CompanionEventBus.Action a = switch (action) {
                    case "jump" -> CompanionEventBus.Action.JUMP;
                    case "sit" -> CompanionEventBus.Action.SIT;
                    case "wave" -> CompanionEventBus.Action.WAVE;
                    case "cheer" -> CompanionEventBus.Action.CHEER;
                    case "sleep" -> CompanionEventBus.Action.SLEEP;
                    default -> null;
                };
                if (a == null) return "unknown action";
                CompanionEventBus.act(a, pack);
                return "done";
            }
            case "set_reminder" -> {
                int minutes = input.get("minutes") instanceof Number n ? n.intValue() : 0;
                String msg = String.valueOf(input.getOrDefault("message", "")).strip();
                if (minutes < 1 || minutes > 1440 || msg.isEmpty()) return "invalid reminder";
                com.group_finity.mascot.rituals.ReminderService.remindIn(minutes, msg);
                return "reminder set for " + minutes + " minutes";
            }
            case "start_focus_session" -> {
                if (com.group_finity.mascot.focus.FocusService.session().phase() != com.group_finity.mascot.focus.FocusSession.Phase.IDLE) return "a focus session is already running";
                com.group_finity.mascot.focus.FocusService.start();
                return "focus session started";
            }
            case "remember_fact" -> { return ChatMemory.remember(pack, String.valueOf(input.getOrDefault("fact", ""))); }
            default -> { return "unknown tool"; }
        }
    }

    private static String friendly(Exception ex) {
        String m = ex.getMessage() == null ? ex.getClass().getSimpleName() : ex.getMessage();
        String name = ex.getClass().getName();
        if (name.contains("Unauthorized") || m.contains("401")) return Theme.t("المفتاح غير صالح. تحقق منه في إعدادات المحادثة.", "The API key was rejected. Check it in chat settings.");
        if (name.contains("RateLimit") || m.contains("429")) return Theme.t("الخدمة مشغولة الآن، حاول بعد قليل.", "The service is busy. Try again shortly.");
        if (ex instanceof java.net.ConnectException || m.contains("Connection refused")) return Theme.t("تعذر الاتصال. هل Ollama يعمل؟", "Couldn't connect. Is Ollama running?");
        return Theme.t("تعذر الحصول على رد: ", "Couldn't get a reply: ") + (m.length() > 160 ? m.substring(0, 160) : m);
    }

    private static void deliver(Consumer<Result> onReply, Result result) {
        if (onReply != null) javax.swing.SwingUtilities.invokeLater(() -> onReply.accept(result));
    }
}

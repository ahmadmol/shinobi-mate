package com.group_finity.mascot.ai;

import java.util.List;
import java.util.Map;

/**
 * The only actions the model may request. Everything is executed through CompanionEventBus or
 * existing services; there are no system commands, file access or network tools.
 */
public final class ChatTools {
    public record Def(String name, String description, Map<String, Map<String, Object>> properties, List<String> required) { }

    public static final List<Def> ALL = List.of(
            new Def("companion_action", "Make the companion do a visible action on the desktop: jump, sit, wave, cheer or sleep.",
                    Map.of("action", Map.of("type", "string", "enum", List.of("jump", "sit", "wave", "cheer", "sleep"))), List.of("action")),
            new Def("set_reminder", "Remind the user once after a number of minutes (1-1440) with a short message.",
                    Map.of("minutes", Map.of("type", "integer", "minimum", 1, "maximum", 1440),
                            "message", Map.of("type", "string", "maxLength", 200)), List.of("minutes", "message")),
            new Def("start_focus_session", "Start a Pomodoro focus session using the user's configured focus and break lengths.",
                    Map.of(), List.of()),
            new Def("remember_fact", "Save one short, harmless fact the user explicitly shared about themselves (e.g. favourite anime, name to call them). Never store secrets, passwords or sensitive data.",
                    Map.of("fact", Map.of("type", "string", "maxLength", 200)), List.of("fact")));

    private ChatTools() { }
}

package com.group_finity.mascot.ai;

import java.util.List;
import java.util.Map;

/** A chat backend. Implementations run on a background thread and may block. */
public interface ChatProvider {
    record Turn(String role, String text) { }

    /** Executes a companion tool call locally and returns a short result for the model. */
    interface ToolExecutor { String execute(String name, Map<String, Object> input); }

    /** Final reply text plus the host that received the conversation ("" when fully local). */
    record Reply(String text, String sentTo) { }

    Reply chat(String systemPrompt, List<Turn> history, ToolExecutor tools) throws Exception;

    /** True when the conversation never leaves this computer. */
    boolean local();

    String describe();
}

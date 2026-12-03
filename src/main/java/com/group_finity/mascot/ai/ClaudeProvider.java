package com.group_finity.mascot.ai;

import com.anthropic.client.AnthropicClient;
import com.anthropic.client.okhttp.AnthropicOkHttpClient;
import com.anthropic.core.JsonValue;
import com.anthropic.models.messages.ContentBlock;
import com.anthropic.models.messages.ContentBlockParam;
import com.anthropic.models.messages.Message;
import com.anthropic.models.messages.MessageCreateParams;
import com.anthropic.models.messages.MessageParam;
import com.anthropic.models.messages.OutputConfig;
import com.anthropic.models.messages.Tool;
import com.anthropic.models.messages.ToolResultBlockParam;
import com.anthropic.models.messages.ToolUseBlock;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Claude through the official Anthropic Java SDK, with the user's own API key. */
public final class ClaudeProvider implements ChatProvider {
    public static final String DEFAULT_MODEL = "claude-opus-5-5";
    private static final int MAX_TOOL_ROUNDS = 3;
    private static final java.util.Set<String> FALLBACK_MODELS = java.util.Set.of("claude-opus-5-5", "claude-opus-5", "claude-sonnet-5-5", "claude-fable-5-2", "claude-fable-5-1");
    private final AnthropicClient client;
    private final String model;

    public ClaudeProvider(String apiKey, String model) {
        this.client = AnthropicOkHttpClient.builder().apiKey(apiKey).timeout(Duration.ofSeconds(90)).build();
        this.model = model == null || model.isBlank() ? DEFAULT_MODEL : model.trim();
    }

    @Override public boolean local() { return false; }
    @Override public String describe() { return "api.anthropic.com (" + model + ")"; }

    @Override
    public Reply chat(String systemPrompt, List<Turn> history, ToolExecutor tools) {
        List<MessageParam> messages = new ArrayList<>();
        for (Turn t : history) messages.add("assistant".equals(t.role()) ? MessageParam.ofAssistant(t.text()) : MessageParam.ofUser(t.text()));
        StringBuilder spoken = new StringBuilder();
        for (int round = 0; round <= MAX_TOOL_ROUNDS; round++) {
            MessageCreateParams.Builder params = MessageCreateParams.builder()
                    .model(model)
                    .maxTokens(16000L)
                    .system(systemPrompt)
                    // Casual chat does well at low effort; thinking is managed by the model.
                    .outputConfig(OutputConfig.builder().effort(OutputConfig.Effort.LOW).build());
            if (FALLBACK_MODELS.contains(model)) {
                // Server-side refusal fallback (routes by refusal category) on models that support it.
                params.putAdditionalHeader("anthropic-beta", "server-side-fallback-2026-07-01")
                        .putAdditionalBodyProperty("fallbacks", JsonValue.from("default"));
            }
            for (ChatTools.Def def : ChatTools.ALL) params.addTool(tool(def));
            for (MessageParam m : messages) params.addMessage(m);
            Message response = client.messages().create(params.build());
            String stop = response.stopReason().map(Object::toString).orElse("");
            if (stop.equals("refusal")) {
                return new Reply(com.group_finity.mascot.ui.Theme.t("لا أستطيع المساعدة في هذا، لنتحدث عن شيء آخر 🙂", "I can't help with that one. Let's talk about something else 🙂"), describe());
            }
            List<ContentBlockParam> results = new ArrayList<>();
            for (ContentBlock block : response.content()) {
                block.text().ifPresent(t -> { if (spoken.length() > 0) spoken.append('\n'); spoken.append(t.text()); });
                if (block.toolUse().isPresent()) {
                    ToolUseBlock use = block.toolUse().get();
                    String result;
                    try {
                        @SuppressWarnings("unchecked") Map<String, Object> input = use._input().convert(Map.class);
                        result = tools.execute(use.name(), input == null ? Map.of() : input);
                    } catch (RuntimeException ex) {
                        result = "error: " + ex.getMessage();
                    }
                    results.add(ContentBlockParam.ofToolResult(ToolResultBlockParam.builder().toolUseId(use.id()).content(result).build()));
                }
            }
            if (!stop.equals("tool_use") || results.isEmpty()) break;
            messages.add(response.toParam());
            messages.add(MessageParam.ofUserOfContentBlockParams(results));
        }
        return new Reply(spoken.toString().strip(), describe());
    }

    private static Tool tool(ChatTools.Def def) {
        Tool.InputSchema.Properties.Builder props = Tool.InputSchema.Properties.builder();
        def.properties().forEach((name, schema) -> props.putAdditionalProperty(name, JsonValue.from(schema)));
        return Tool.builder()
                .name(def.name())
                .description(def.description())
                .inputSchema(Tool.InputSchema.builder().properties(props.build()).required(def.required()).build())
                .build();
    }
}

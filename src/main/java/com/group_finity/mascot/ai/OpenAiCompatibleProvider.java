package com.group_finity.mascot.ai;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.Map;

/**
 * Non-Claude backends that speak the common /v1/chat/completions format: a local Ollama server
 * (default http://localhost:11434/v1, fully offline) or any other compatible endpoint the user configures.
 */
public final class OpenAiCompatibleProvider implements ChatProvider {
    public static final String OLLAMA_URL = "http://localhost:11434/v1";
    private static final ObjectMapper JSON = new ObjectMapper();
    private static final int MAX_TOOL_ROUNDS = 3;
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).followRedirects(HttpClient.Redirect.NEVER).build();
    private final String baseUrl, apiKey, model;

    public OpenAiCompatibleProvider(String baseUrl, String apiKey, String model) {
        String url = baseUrl == null || baseUrl.isBlank() ? OLLAMA_URL : baseUrl.trim();
        if (url.endsWith("/")) url = url.substring(0, url.length() - 1);
        URI uri = URI.create(url);
        boolean loopback = "localhost".equalsIgnoreCase(uri.getHost()) || "127.0.0.1".equals(uri.getHost()) || "[::1]".equals(uri.getHost());
        if (!"https".equalsIgnoreCase(uri.getScheme()) && !loopback) throw new IllegalArgumentException("Remote chat endpoints must use HTTPS");
        this.baseUrl = url;
        this.apiKey = apiKey == null ? "" : apiKey;
        this.model = model == null || model.isBlank() ? "llama3.1" : model.trim();
    }

    @Override public boolean local() {
        String host = URI.create(baseUrl).getHost();
        return "localhost".equalsIgnoreCase(host) || "127.0.0.1".equals(host) || "[::1]".equals(host);
    }

    @Override public String describe() { return (local() ? "local " : "") + URI.create(baseUrl).getHost() + " (" + model + ")"; }

    @Override
    public Reply chat(String systemPrompt, List<Turn> history, ToolExecutor tools) throws Exception {
        ArrayNode messages = JSON.createArrayNode();
        messages.addObject().put("role", "system").put("content", systemPrompt);
        for (Turn t : history) messages.addObject().put("role", "assistant".equals(t.role()) ? "assistant" : "user").put("content", t.text());
        StringBuilder spoken = new StringBuilder();
        for (int round = 0; round <= MAX_TOOL_ROUNDS; round++) {
            ObjectNode body = JSON.createObjectNode();
            body.put("model", model);
            body.set("messages", messages);
            body.put("max_tokens", 1024);
            ArrayNode toolList = body.putArray("tools");
            for (ChatTools.Def def : ChatTools.ALL) {
                ObjectNode fn = toolList.addObject().put("type", "function").putObject("function");
                fn.put("name", def.name()).put("description", def.description());
                ObjectNode params = fn.putObject("parameters");
                params.put("type", "object");
                params.set("properties", JSON.valueToTree(def.properties()));
                params.set("required", JSON.valueToTree(def.required()));
            }
            HttpRequest.Builder request = HttpRequest.newBuilder(URI.create(baseUrl + "/chat/completions"))
                    .timeout(Duration.ofSeconds(local() ? 180 : 90))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(JSON.writeValueAsString(body)));
            if (!apiKey.isBlank()) request.header("Authorization", "Bearer " + apiKey);
            HttpResponse<String> response = http.send(request.build(), HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() / 100 != 2) throw new IllegalStateException("Chat endpoint returned HTTP " + response.statusCode());
            if (response.body().length() > 2_000_000) throw new IllegalStateException("Chat reply too large");
            JsonNode message = JSON.readTree(response.body()).path("choices").path(0).path("message");
            String text = message.path("content").asText("");
            if (!text.isBlank()) { if (spoken.length() > 0) spoken.append('\n'); spoken.append(text.strip()); }
            JsonNode calls = message.path("tool_calls");
            if (!calls.isArray() || calls.isEmpty()) break;
            ObjectNode assistant = messages.addObject().put("role", "assistant").put("content", text);
            assistant.set("tool_calls", calls);
            for (JsonNode call : calls) {
                String name = call.path("function").path("name").asText();
                String result;
                try {
                    JsonNode args = call.path("function").path("arguments");
                    @SuppressWarnings("unchecked") Map<String, Object> input = args.isTextual()
                            ? JSON.readValue(args.asText("{}"), Map.class) : JSON.convertValue(args, Map.class);
                    result = tools.execute(name, input == null ? Map.of() : input);
                } catch (Exception ex) {
                    result = "error: " + ex.getMessage();
                }
                messages.addObject().put("role", "tool").put("tool_call_id", call.path("id").asText()).put("content", result);
            }
        }
        return new Reply(spoken.toString().strip(), local() ? "" : describe());
    }
}

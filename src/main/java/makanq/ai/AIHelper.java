package makanq.ai;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.SocketTimeoutException;
import java.net.URI;
import java.net.URL;
import java.net.UnknownHostException;
import java.nio.charset.StandardCharsets;
import makanq.data.Config;
import makanq.exception.AIServiceException;

/**
 * The ONLY class that talks to the AI service. Every AI request in MakanQ
 * goes through ask(String prompt).
 *
 * Provider: ILMU API by YTL AI Labs (OpenAI-compatible Chat Completions).
 *   POST {ILMU_BASE_URL}/chat/completions
 *   Header: Authorization: Bearer {ILMU_API_KEY}
 *
 * Settings are read from config.txt (never hard-coded):
 *   ILMU_API_KEY=sk-...
 *   ILMU_MODEL=ilmu-mini-v3.3            (optional)
 *   ILMU_BASE_URL=https://api.ilmu.ai/v1 (optional)
 *
 * The HTTP request uses java.net.HttpURLConnection, and the JSON is built
 * and read with plain String methods (indexOf, substring) - no JSON library.
 * Any problem (no key, no internet, timeout, bad reply) is reported by
 * throwing AIServiceException so the caller can show a fallback.
 */
public class AIHelper {

    public static final String DEFAULT_BASE_URL = "https://api.ilmu.ai/v1";
    public static final String DEFAULT_MODEL = "ilmu-mini-v3.3";

    private static final int CONNECT_TIMEOUT_MS = 10000;
    private static final int READ_TIMEOUT_MS = 30000;

    private final Config config;

    public AIHelper(Config config) {
        this.config = config;
    }

    /**
     * Sends one prompt to the AI model and returns its text reply.
     *
     * @param prompt the question / instructions for the AI
     * @return the AI's reply as plain text
     * @throws AIServiceException if the key is missing, the network fails,
     *                            the request times out or the reply is bad
     */
    public String ask(String prompt) throws AIServiceException {
        config.reload(); // pick up a key added while the program is running
        String apiKey = getApiKey();
        if (apiKey.isEmpty()) {
            throw new AIServiceException("No AI API key found. Add ILMU_API_KEY to "
                    + config.getFileName() + " (see README).");
        }
        String endpoint = config.get("ILMU_BASE_URL", DEFAULT_BASE_URL);
        if (endpoint.endsWith("/")) {
            endpoint = endpoint.substring(0, endpoint.length() - 1);
        }
        endpoint += "/chat/completions";

        String body = buildRequestJson(getModel(), prompt);
        HttpURLConnection conn = null;
        try {
            URL url = URI.create(endpoint).toURL();
            conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("POST");
            conn.setConnectTimeout(CONNECT_TIMEOUT_MS);
            conn.setReadTimeout(READ_TIMEOUT_MS);
            conn.setDoOutput(true);
            conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
            conn.setRequestProperty("Accept", "application/json");
            conn.setRequestProperty("Authorization", "Bearer " + apiKey);

            // send the JSON body
            try (OutputStream out = conn.getOutputStream()) {
                out.write(body.getBytes(StandardCharsets.UTF_8));
            }

            int code = conn.getResponseCode();
            if (code != 200) {
                String errorText = readAll(conn.getErrorStream());
                throw new AIServiceException(describeHttpError(code, errorText));
            }
            String json = readAll(conn.getInputStream());
            String reply = cleanReply(extractContent(json));
            if (reply.isEmpty()) {
                throw new AIServiceException("The AI returned an empty reply.");
            }
            return reply;
        } catch (UnknownHostException e) {
            throw new AIServiceException("No internet connection (cannot reach " + e.getMessage() + ").", e);
        } catch (SocketTimeoutException e) {
            throw new AIServiceException("The AI service took too long to answer (timeout).", e);
        } catch (IOException e) {
            throw new AIServiceException("Network error while contacting the AI: " + e.getMessage(), e);
        } finally {
            if (conn != null) {
                conn.disconnect();
            }
        }
    }

    /** @return true if config.txt contains a real-looking API key */
    public boolean isConfigured() {
        config.reload();
        return !getApiKey().isEmpty();
    }

    /** @return the model name in use */
    public String getModel() {
        return config.get("ILMU_MODEL", DEFAULT_MODEL);
    }

    /** Reads the key; the placeholder from config.example.txt counts as missing. */
    private String getApiKey() {
        String key = config.get("ILMU_API_KEY", "").trim();
        if (key.startsWith("PASTE") || key.startsWith("your") || key.contains(" ")) {
            return "";
        }
        return key;
    }

    // =====================================================================
    // JSON building and parsing with String methods only
    // =====================================================================

    /**
     * Builds the Chat Completions request body, e.g.
     * {"model":"...","messages":[{"role":"system","content":"..."},
     *  {"role":"user","content":"..."}],"temperature":0.7,"max_tokens":700}
     */
    static String buildRequestJson(String model, String prompt) {
        String system = "You are MakanQ AI, a helpful assistant inside a Malaysian university "
                + "campus food-ordering app. Answer in clear, friendly English. Use plain text, no markdown.";
        return "{"
                + "\"model\":\"" + escapeJson(model) + "\","
                + "\"messages\":["
                + "{\"role\":\"system\",\"content\":\"" + escapeJson(system) + "\"},"
                + "{\"role\":\"user\",\"content\":\"" + escapeJson(prompt) + "\"}"
                + "],"
                + "\"temperature\":0.7,"
                + "\"max_tokens\":700"
                + "}";
    }

    /**
     * Escapes text so it can be placed inside a JSON string.
     * Handles quotes, backslashes, new lines, tabs and control characters.
     */
    static String escapeJson(String text) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c == '"') {
                sb.append("\\\"");
            } else if (c == '\\') {
                sb.append("\\\\");
            } else if (c == '\n') {
                sb.append("\\n");
            } else if (c == '\r') {
                sb.append("\\r");
            } else if (c == '\t') {
                sb.append("\\t");
            } else if (c < 0x20) {
                sb.append(String.format("\\u%04x", (int) c));
            } else {
                sb.append(c);
            }
        }
        return sb.toString();
    }

    /**
     * Finds choices[0].message.content in the reply JSON using indexOf and
     * substring. The reply looks like:
     * {"id":"...","choices":[{"index":0,"message":{"role":"assistant",
     *   "content":"Hello!"},"finish_reason":"stop"}],...}
     */
    static String extractContent(String json) throws AIServiceException {
        int choices = json.indexOf("\"choices\"");
        if (choices < 0) {
            throw new AIServiceException("Unexpected AI reply (no choices): " + preview(json));
        }
        int message = json.indexOf("\"message\"", choices);
        if (message < 0) {
            throw new AIServiceException("Unexpected AI reply (no message): " + preview(json));
        }
        // "\"content\"" with the leading quote does NOT match "reasoning_content"
        int key = json.indexOf("\"content\"", message);
        if (key < 0) {
            throw new AIServiceException("Unexpected AI reply (no content): " + preview(json));
        }
        int colon = json.indexOf(':', key + 9);
        int pos = colon + 1;
        while (pos < json.length() && Character.isWhitespace(json.charAt(pos))) {
            pos++;
        }
        if (pos >= json.length() || json.charAt(pos) != '"') {
            throw new AIServiceException("The AI reply had no text content.");
        }
        // find the closing quote that is not escaped
        int end = pos + 1;
        while (end < json.length()) {
            char c = json.charAt(end);
            if (c == '\\') {
                end += 2; // skip the escaped character
                continue;
            }
            if (c == '"') {
                break;
            }
            end++;
        }
        if (end >= json.length()) {
            throw new AIServiceException("The AI reply was cut off.");
        }
        return unescapeJson(json.substring(pos + 1, end));
    }

    /** Turns JSON escapes (\n, \", \\, é ...) back into normal characters. */
    static String unescapeJson(String s) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c != '\\' || i + 1 >= s.length()) {
                sb.append(c);
                continue;
            }
            char n = s.charAt(++i);
            switch (n) {
                case 'n':
                    sb.append('\n');
                    break;
                case 't':
                    sb.append('\t');
                    break;
                case 'r':
                    break; // drop carriage returns
                case 'b':
                case 'f':
                    break;
                case 'u':
                    if (i + 4 < s.length()) {
                        try {
                            sb.append((char) Integer.parseInt(s.substring(i + 1, i + 5), 16));
                            i += 4;
                        } catch (NumberFormatException e) {
                            sb.append("\\u");
                        }
                    }
                    break;
                default:
                    sb.append(n); // \" \\ \/
            }
        }
        return sb.toString();
    }

    /**
     * Removes hidden "thinking" blocks and simple markdown symbols so the reply
     * looks clean in the console and the GUI.
     */
    static String cleanReply(String text) {
        String t = text;
        int start = t.indexOf("<think>");
        while (start >= 0) {
            int stop = t.indexOf("</think>", start);
            if (stop < 0) {
                t = t.substring(0, start);
                break;
            }
            t = t.substring(0, start) + t.substring(stop + 8);
            start = t.indexOf("<think>");
        }
        t = t.replace("**", "").replace("##", "").replace("`", "");
        return t.trim();
    }

    /** Reads a whole stream into a String (UTF-8). */
    private static String readAll(InputStream in) throws IOException {
        if (in == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                sb.append(line).append('\n');
            }
        }
        return sb.toString();
    }

    /** Gives a friendly explanation for common HTTP error codes. */
    private static String describeHttpError(int code, String body) {
        String reason;
        if (code == 401 || code == 403) {
            reason = "the API key was rejected - check ILMU_API_KEY in config.txt";
        } else if (code == 404) {
            reason = "endpoint or model not found - check ILMU_BASE_URL / ILMU_MODEL";
        } else if (code == 429) {
            reason = "too many requests or credits used up - try again later";
        } else if (code >= 500) {
            reason = "the AI server had a problem - try again later";
        } else {
            reason = "request refused";
        }
        return "AI service error " + code + ": " + reason + ". " + preview(body);
    }

    private static String preview(String text) {
        String t = text == null ? "" : text.trim().replace('\n', ' ');
        return t.length() > 150 ? t.substring(0, 150) + "..." : t;
    }
}

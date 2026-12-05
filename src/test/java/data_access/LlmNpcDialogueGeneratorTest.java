package data_access;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;
import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import use_case.talk_to_npc.NpcDialogueException;
import use_case.talk_to_npc.NpcDialogueRequest;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

/**
 * Tests the LLM generator without the internet, a key, or any cost.
 *
 * Each test starts a tiny pretend "LLM" web server on this computer and
 * points the generator at it. The pretend server remembers what it was
 * sent and answers with whatever the test tells it to, so we can check
 * both what the generator asks for and how it copes with every kind of
 * answer, good and bad.
 *
 * To try the real thing, run manual.TryTheLlm instead.
 */
class LlmNpcDialogueGeneratorTest {

    private HttpServer server;
    private String baseUrl;

    // What the pretend server will answer with.
    private int statusToSend = 200;
    private String bodyToSend = "";
    private long delayMillis = 0;

    // What the pretend server was sent.
    private String pathReceived;
    private String authorizationReceived;
    private String bodyReceived;

    @BeforeEach
    void startPretendServer() throws IOException {
        // Port 0 means "pick any free port".
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/", new HttpHandler() {
            @Override
            public void handle(HttpExchange exchange) throws IOException {
                pathReceived = exchange.getRequestURI().getPath();
                authorizationReceived = exchange.getRequestHeaders().getFirst("Authorization");
                bodyReceived = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);

                try {
                    Thread.sleep(delayMillis);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }

                byte[] bytes = bodyToSend.getBytes(StandardCharsets.UTF_8);
                exchange.getResponseHeaders().add("Content-Type", "application/json");
                exchange.sendResponseHeaders(statusToSend, bytes.length);
                OutputStream out = exchange.getResponseBody();
                out.write(bytes);
                out.close();
            }
        });
        server.start();
        baseUrl = "http://127.0.0.1:" + server.getAddress().getPort();
    }

    @AfterEach
    void stopPretendServer() {
        server.stop(0);
    }

    /** A generator that talks to the pretend server and gives up after 3 seconds. */
    private LlmNpcDialogueGenerator makeGenerator() {
        return new LlmNpcDialogueGenerator("test-key", 3000, baseUrl);
    }

    private NpcDialogueRequest makeRequest() {
        return new NpcDialogueRequest("Shawarma Lady", "Blunt but kind.", "unknown",
                "Day 2 of 7. Energy 40 out of 100.", "Complain about the prices", "She glares at you.");
    }

    /**
     * Builds a normal, successful answer from the API whose text is the
     * given string. This is the shape the real Messages API uses.
     */
    private String messageWithText(String text) {
        JSONObject textBlock = new JSONObject();
        textBlock.put("type", "text");
        textBlock.put("text", text);
        return messageWithBlocks(new JSONArray().put(textBlock), "end_turn");
    }

    private String messageWithBlocks(JSONArray blocks, String stopReason) {
        JSONObject usage = new JSONObject();
        usage.put("input_tokens", 100);
        usage.put("output_tokens", 20);

        JSONObject message = new JSONObject();
        message.put("id", "msg_test");
        message.put("type", "message");
        message.put("role", "assistant");
        message.put("model", LlmNpcDialogueGenerator.MODEL);
        message.put("content", blocks);
        message.put("stop_reason", stopReason);
        message.put("stop_sequence", JSONObject.NULL);
        message.put("usage", usage);
        return message.toString();
    }

    /** An error answer from the API, in the shape the real API uses. */
    private String errorBody(String type, String message) {
        JSONObject error = new JSONObject();
        error.put("type", type);
        error.put("message", message);
        JSONObject body = new JSONObject();
        body.put("type", "error");
        body.put("error", error);
        return body.toString();
    }

    /** Checks that generating a reply fails, and returns the reason given. */
    private String assertGenerateFails(LlmNpcDialogueGenerator generator) {
        try {
            generator.generate(makeRequest());
            fail("Expected the generator to fail.");
            return null;
        } catch (NpcDialogueException e) {
            return e.getMessage();
        }
    }

    // ---------- when the LLM answers properly ----------

    @Test
    void returnsTheReplyTheLlmWrote() {
        bodyToSend = messageWithText("{\"reply\": \"Tahini does not grow on trees, kid. Next!\"}");

        String reply = makeGenerator().generate(makeRequest());

        assertEquals("Tahini does not grow on trees, kid. Next!", reply);
    }

    @Test
    void sendsTheRequestToTheMessagesEndpointWithTheKey() {
        bodyToSend = messageWithText("{\"reply\": \"Next!\"}");

        makeGenerator().generate(makeRequest());

        assertEquals("/v1/messages", pathReceived);
        // The SDK decides how the key is sent. All we care about is that
        // the key we gave it is the one that goes out.
        assertTrue(authorizationReceived.contains("test-key"));
    }

    @Test
    void asksForTheRightModelAndAShortJsonAnswer() {
        bodyToSend = messageWithText("{\"reply\": \"Next!\"}");

        makeGenerator().generate(makeRequest());

        JSONObject sent = new JSONObject(bodyReceived);
        assertEquals("claude-haiku-5-5", sent.getString("model"));
        assertEquals(LlmNpcDialogueGenerator.SYSTEM_PROMPT, sent.getString("system"));

        JSONObject outputConfig = sent.getJSONObject("output_config");
        assertEquals("low", outputConfig.getString("effort"));
        JSONObject format = outputConfig.getJSONObject("format");
        assertEquals("json_schema", format.getString("type"));
        JSONObject schema = format.getJSONObject("schema");
        assertEquals("object", schema.getString("type"));
        assertEquals("string", schema.getJSONObject("properties").getJSONObject("reply").getString("type"));
        assertEquals("reply", schema.getJSONArray("required").getString(0));
        assertFalse(schema.getBoolean("additionalProperties"));

        // These would be rejected by this model, so they must not be sent.
        assertFalse(sent.has("temperature"));
        assertFalse(sent.has("top_p"));
    }

    @Test
    void sendsTheCharacterAndThePlayersChoiceAsTheUserMessage() {
        bodyToSend = messageWithText("{\"reply\": \"Next!\"}");

        makeGenerator().generate(makeRequest());

        JSONArray messages = new JSONObject(bodyReceived).getJSONArray("messages");
        assertEquals(1, messages.length());
        assertEquals("user", messages.getJSONObject(0).getString("role"));
        String content = messages.getJSONObject(0).get("content").toString();
        assertTrue(content.contains("Shawarma Lady"));
        assertTrue(content.contains("Complain about the prices"));
        assertTrue(content.contains("She glares at you."));
    }

    @Test
    void skipsThinkingBlocksAndReadsTheTextBlock() {
        // The model may think before it answers. The thinking comes back
        // as its own block in front of the text.
        JSONObject thinkingBlock = new JSONObject();
        thinkingBlock.put("type", "thinking");
        thinkingBlock.put("thinking", "");
        thinkingBlock.put("signature", "abc");
        JSONObject textBlock = new JSONObject();
        textBlock.put("type", "text");
        textBlock.put("text", "{\"reply\": \"Next!\"}");
        bodyToSend = messageWithBlocks(new JSONArray().put(thinkingBlock).put(textBlock), "end_turn");

        assertEquals("Next!", makeGenerator().generate(makeRequest()));
    }

    // ---------- when something goes wrong ----------

    @Test
    void failsWhenTheKeyIsNotAccepted() {
        statusToSend = 401;
        bodyToSend = errorBody("authentication_error", "invalid x-api-key");

        String reason = assertGenerateFails(makeGenerator());

        // The reason should point whoever is running the game at the fix.
        assertTrue(reason.contains("LLM_API_KEY"));
    }

    @Test
    void failsWhenTheApiSaysThereAreTooManyRequests() {
        statusToSend = 429;
        bodyToSend = errorBody("rate_limit_error", "slow down");

        assertGenerateFails(makeGenerator());
    }

    @Test
    void failsWhenTheApiHasAServerError() {
        statusToSend = 500;
        bodyToSend = errorBody("api_error", "something broke");

        assertGenerateFails(makeGenerator());
    }

    @Test
    void failsWhenTheApiRejectsTheRequest() {
        statusToSend = 400;
        bodyToSend = errorBody("invalid_request_error", "bad request");

        assertGenerateFails(makeGenerator());
    }

    @Test
    void failsWhenTheLlmDeclinesToAnswer() {
        bodyToSend = messageWithBlocks(new JSONArray(), "refusal");

        assertGenerateFails(makeGenerator());
    }

    @Test
    void failsWhenTheLlmRunsOutOfRoom() {
        JSONObject textBlock = new JSONObject();
        textBlock.put("type", "text");
        textBlock.put("text", "{\"reply\": \"Next! And anoth");
        bodyToSend = messageWithBlocks(new JSONArray().put(textBlock), "max_tokens");

        assertGenerateFails(makeGenerator());
    }

    @Test
    void failsWhenTheAnswerHasNoText() {
        bodyToSend = messageWithBlocks(new JSONArray(), "end_turn");

        assertGenerateFails(makeGenerator());
    }

    @Test
    void failsWhenTheTextIsNotTheJsonWeAskedFor() {
        bodyToSend = messageWithText("Here you go: Next!");

        assertGenerateFails(makeGenerator());
    }

    @Test
    void failsWhenTheReplyIsLongerThanFortyWords() {
        String longReply = "";
        for (int i = 0; i < 41; i++) {
            longReply = longReply + "word ";
        }
        bodyToSend = messageWithText("{\"reply\": \"" + longReply.trim() + "\"}");

        assertGenerateFails(makeGenerator());
    }

    @Test
    void failsQuicklyWhenTheLlmIsTooSlow() {
        bodyToSend = messageWithText("{\"reply\": \"Next!\"}");
        // The server waits 1.5 seconds, but this generator only waits 200 ms.
        delayMillis = 1500;
        LlmNpcDialogueGenerator impatient = new LlmNpcDialogueGenerator("test-key", 200, baseUrl);

        long startedAt = System.currentTimeMillis();
        assertGenerateFails(impatient);
        long waited = System.currentTimeMillis() - startedAt;

        assertTrue(waited < 1200, "waited " + waited + " ms, which is far past the limit");
    }

    @Test
    void failsWhenNothingIsListening() {
        // Stop the server so the address leads nowhere, like having no internet.
        server.stop(0);

        assertGenerateFails(makeGenerator());
    }

    // ---------- the prompt ----------

    @Test
    void userMessageDescribesTheMoment() {
        NpcDialogueRequest request = new NpcDialogueRequest("Stressed TA", "Tired and dry.",
                "Snow, -8 degrees", "Day 3 of 7. Energy 20 out of 100.",
                "Ask for an extension", "The TA laughs. \"No.\"");

        String message = LlmNpcDialogueGenerator.buildUserMessage(request);

        assertTrue(message.contains("Character: Stressed TA"));
        assertTrue(message.contains("About the character: Tired and dry."));
        assertTrue(message.contains("Weather today: Snow, -8 degrees"));
        assertTrue(message.contains("How the player is doing: Day 3 of 7. Energy 20 out of 100."));
        assertTrue(message.contains("The player chose to: Ask for an extension"));
        assertTrue(message.contains("Scripted line (what happens): The TA laughs. \"No.\""));
    }

    @Test
    void userMessageLeavesOutTheWeatherAndPersonaWhenThereAreNone() {
        NpcDialogueRequest request = new NpcDialogueRequest("Stressed TA", "",
                "unknown", "Day 3 of 7.", "Ask for an extension", "The TA laughs.");

        String message = LlmNpcDialogueGenerator.buildUserMessage(request);

        assertFalse(message.contains("Weather"));
        assertFalse(message.contains("About the character"));
        assertTrue(message.contains("Character: Stressed TA"));
    }

    @Test
    void theInstructionsAskForAShortJsonReplyThatKeepsTheFacts() {
        String prompt = LlmNpcDialogueGenerator.SYSTEM_PROMPT;

        assertTrue(prompt.contains("\"reply\""));
        assertTrue(prompt.contains("35 words"));
        assertTrue(prompt.contains("Keep every price"));
    }
}

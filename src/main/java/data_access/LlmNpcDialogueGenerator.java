package data_access;

import com.anthropic.client.AnthropicClient;
import com.anthropic.client.okhttp.AnthropicOkHttpClient;
import com.anthropic.core.JsonValue;
import com.anthropic.errors.AnthropicException;
import com.anthropic.errors.AnthropicIoException;
import com.anthropic.errors.AnthropicServiceException;
import com.anthropic.errors.RateLimitException;
import com.anthropic.errors.UnauthorizedException;
import com.anthropic.models.messages.ContentBlock;
import com.anthropic.models.messages.JsonOutputFormat;
import com.anthropic.models.messages.Message;
import com.anthropic.models.messages.MessageCreateParams;
import com.anthropic.models.messages.OutputConfig;
import com.anthropic.models.messages.StopReason;
import use_case.talk_to_npc.NpcDialogueException;
import use_case.talk_to_npc.NpcDialogueGeneratorInterface;
import use_case.talk_to_npc.NpcDialogueRequest;
import use_case.talk_to_npc.TalkToNpcInteractor;

import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Asks an LLM (Claude, through the Anthropic API) to write a character's
 * reply in that character's own voice.
 *
 * This is the only class in the game that talks to the LLM. It sends the
 * character's persona, how the player is doing, what the player said and
 * the scripted line, and asks for one short line back as JSON.
 *
 * It is allowed to fail. If anything goes wrong (no internet, a bad key,
 * a slow or strange answer) it throws an NpcDialogueException, and the
 * FallbackNpcDialogueGenerator that wraps it shows the scripted line.
 * The game never depends on this class working.
 */
public class LlmNpcDialogueGenerator implements NpcDialogueGeneratorInterface {

    /**
     * Claude Haiku is the small, fast Claude model. The replies are one
     * short line each and the player is waiting, so speed matters more
     * here than the extra ability of a bigger model.
     */
    public static final String MODEL = "claude-haiku-5-5";

    /**
     * Room for the answer. The reply itself is tiny, but the model may
     * think for a moment first and that thinking counts towards this.
     */
    private static final long MAX_TOKENS = 1024;

    /** The instructions that are the same for every character and every reply. */
    static final String SYSTEM_PROMPT =
            "You write single lines of dialogue for characters in UofTears, a comedy survival game "
            + "about a University of Toronto student trying to get through one rough week.\n\n"
            + "Each request describes a character, how the player is doing, what the player just "
            + "said, and a scripted line that says what happens at this moment. Rewrite the scripted "
            + "line the way this character would really say it, reacting to the player's situation "
            + "where it fits.\n\n"
            + "The game has already decided what happens, so the facts in the scripted line are "
            + "fixed. Keep every price, every item that changes hands, and whether the character "
            + "helps or refuses exactly as scripted. Do not add any new offer, reward, price or "
            + "promise.\n\n"
            + "Write what the character says, with at most one short action. Use 35 words or fewer. "
            + "Keep the humour light and suitable for a classroom demo.\n\n"
            + "Answer with a JSON object that has one field, \"reply\", holding the line.";

    private final AnthropicClient client;

    /**
     * @param apiKey        the Anthropic API key (see LlmApiKey)
     * @param timeoutMillis how long one request may take before it is abandoned
     */
    public LlmNpcDialogueGenerator(String apiKey, long timeoutMillis) {
        this(apiKey, timeoutMillis, null);
    }

    /**
     * @param baseUrl where to send the requests. Null means the real
     *                Anthropic API. The tests pass the address of a small
     *                pretend server so they never use the internet.
     */
    LlmNpcDialogueGenerator(String apiKey, long timeoutMillis, String baseUrl) {
        AnthropicOkHttpClient.Builder builder = AnthropicOkHttpClient.builder()
                .apiKey(apiKey)
                .timeout(Duration.ofMillis(timeoutMillis))
                // No automatic retries: a retry would double the wait, and
                // the scripted line is a better use of the player's time.
                .maxRetries(0);
        if (baseUrl != null) {
            builder.baseUrl(baseUrl);
        }
        this.client = builder.build();
    }

    @Override
    public String generate(NpcDialogueRequest request) {
        MessageCreateParams params = MessageCreateParams.builder()
                .model(MODEL)
                .maxTokens(MAX_TOKENS)
                .system(SYSTEM_PROMPT)
                .outputConfig(OutputConfig.builder()
                        // "Low effort" tells the model this is a quick job,
                        // which keeps the answer fast.
                        .effort(OutputConfig.Effort.LOW)
                        // Makes the API promise the answer is JSON in the
                        // shape we describe, with nothing before or after it.
                        .format(JsonOutputFormat.builder().schema(makeReplySchema()).build())
                        .build())
                .addUserMessage(buildUserMessage(request))
                .build();

        Message response;
        try {
            response = client.messages().create(params);
        } catch (UnauthorizedException e) {
            throw new NpcDialogueException("the API key was not accepted (check "
                    + LlmApiKey.VARIABLE_NAME + ")", e);
        } catch (RateLimitException e) {
            throw new NpcDialogueException("the LLM is getting too many requests right now", e);
        } catch (AnthropicServiceException e) {
            throw new NpcDialogueException("the LLM API answered with an error: " + e.getMessage(), e);
        } catch (AnthropicIoException e) {
            throw new NpcDialogueException("the LLM could not be reached, or it took too long", e);
        } catch (AnthropicException e) {
            throw new NpcDialogueException("the request to the LLM failed: " + e.getMessage(), e);
        }

        // The model can decline to answer, or run out of room before it
        // finishes. Either way there is no complete reply to use.
        if (response.stopReason().isPresent()) {
            StopReason stopReason = response.stopReason().get();
            if (stopReason.equals(StopReason.REFUSAL)) {
                throw new NpcDialogueException("the LLM declined to write this line");
            }
            if (stopReason.equals(StopReason.MAX_TOKENS)) {
                throw new NpcDialogueException("the LLM ran out of room before finishing its answer");
            }
        }

        return NpcReplyParser.parse(readText(response));
    }

    /**
     * Collects the text out of a response. A response is a list of
     * blocks, and some of them can be the model's thinking, so we go by
     * each block's type instead of assuming the first one is the answer.
     */
    private String readText(Message response) {
        String text = "";
        List<ContentBlock> blocks = response.content();
        for (int i = 0; i < blocks.size(); i++) {
            ContentBlock block = blocks.get(i);
            if (block.isText()) {
                text = text + block.asText().text();
            }
        }
        if (text.isEmpty()) {
            throw new NpcDialogueException("the LLM's answer had no text in it");
        }
        return text;
    }

    /**
     * Writes the part of the prompt that changes every time: who is
     * speaking, how the player is doing, and what was just said.
     */
    static String buildUserMessage(NpcDialogueRequest request) {
        String message = "Character: " + request.getNpcName() + "\n";
        if (!request.getPersona().isEmpty()) {
            message = message + "About the character: " + request.getPersona() + "\n";
        }
        // Until the game has real weather (Story 9) there is nothing to
        // say about it, and "unknown" would only confuse the model.
        if (!TalkToNpcInteractor.WEATHER_UNKNOWN.equals(request.getWeather())) {
            message = message + "Weather today: " + request.getWeather() + "\n";
        }
        message = message + "How the player is doing: " + request.getPlayerSummary() + "\n";
        message = message + "The player chose to: " + request.getPlayerChoice() + "\n";
        message = message + "Scripted line (what happens): " + request.getScriptedLine() + "\n";
        return message;
    }

    /**
     * Describes the JSON we want back: an object with exactly one field,
     * "reply", which is a string. In JSON Schema that is
     *
     *   { "type": "object",
     *     "properties": { "reply": { "type": "string" } },
     *     "required": ["reply"],
     *     "additionalProperties": false }
     */
    private JsonOutputFormat.Schema makeReplySchema() {
        Map<String, Object> replyField = new HashMap<String, Object>();
        replyField.put("type", "string");

        Map<String, Object> properties = new HashMap<String, Object>();
        properties.put("reply", replyField);

        List<String> required = new ArrayList<String>();
        required.add("reply");

        return JsonOutputFormat.Schema.builder()
                .putAdditionalProperty("type", JsonValue.from("object"))
                .putAdditionalProperty("properties", JsonValue.from(properties))
                .putAdditionalProperty("required", JsonValue.from(required))
                .putAdditionalProperty("additionalProperties", JsonValue.from(false))
                .build();
    }
}

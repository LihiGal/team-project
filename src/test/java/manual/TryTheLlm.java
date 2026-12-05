package manual;

import data_access.LlmApiKey;
import data_access.LlmNpcDialogueGenerator;
import use_case.talk_to_npc.NpcDialogueException;
import use_case.talk_to_npc.NpcDialogueRequest;

/**
 * Asks the REAL LLM for one line, to check that your key and internet
 * connection work. Run this class by hand (right-click, Run).
 *
 * It is not a JUnit test on purpose: it needs a key, it needs the
 * internet, and every run costs a tiny amount of money, so "mvn test"
 * must never run it. The automatic tests for the LLM code are in
 * data_access.LlmNpcDialogueGeneratorTest and use a pretend server.
 */
public class TryTheLlm {

    public static void main(String[] args) {
        String apiKey = LlmApiKey.find();
        if (apiKey == null) {
            System.out.println("No key found. Set the " + LlmApiKey.VARIABLE_NAME
                    + " environment variable, or put it in a " + LlmApiKey.ENV_FILE_NAME
                    + " file (see .env.example).");
            return;
        }

        NpcDialogueRequest request = new NpcDialogueRequest(
                "Shawarma Lady",
                "Has run the busiest food truck on St. George Street for twenty years. Blunt, "
                        + "fast-talking and impatient, but has a soft spot for hungry students. "
                        + "Calls everyone 'kid'.",
                "unknown",
                "Day 3 of 7. Energy 25 out of 100, Sanity 40 out of 100, "
                        + "Academic Survival 55 out of 100, Money $4.",
                "Complain about the prices",
                "She points her tongs at you. \"You think tahini grows on trees? Next!\" "
                        + "Everyone in line is staring. You walk away embarrassed.");

        LlmNpcDialogueGenerator generator = new LlmNpcDialogueGenerator(apiKey, 10000);
        long startedAt = System.currentTimeMillis();
        try {
            String reply = generator.generate(request);
            long took = System.currentTimeMillis() - startedAt;
            System.out.println("The LLM replied in " + took + " ms:");
            System.out.println(reply);
        } catch (NpcDialogueException e) {
            System.out.println("The LLM did not give a usable reply: " + e.getMessage());
        }
    }
}

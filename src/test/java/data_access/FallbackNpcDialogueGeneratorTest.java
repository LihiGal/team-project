package data_access;

import org.junit.jupiter.api.Test;
import use_case.talk_to_npc.NpcDialogueException;
import use_case.talk_to_npc.NpcDialogueGeneratorInterface;
import use_case.talk_to_npc.NpcDialogueRequest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FallbackNpcDialogueGeneratorTest {

    /** A generator that always answers with the same line, straight away. */
    private static class QuickGenerator implements NpcDialogueGeneratorInterface {
        private final String reply;
        private int timesAsked = 0;

        QuickGenerator(String reply) {
            this.reply = reply;
        }

        @Override
        public String generate(NpcDialogueRequest request) {
            timesAsked = timesAsked + 1;
            return reply;
        }
    }

    /** A generator that always fails, like an LLM with no internet. */
    private static class BrokenGenerator implements NpcDialogueGeneratorInterface {
        @Override
        public String generate(NpcDialogueRequest request) {
            throw new NpcDialogueException("no internet");
        }
    }

    /** A generator that fails with an exception nobody planned for. */
    private static class CrashingGenerator implements NpcDialogueGeneratorInterface {
        @Override
        public String generate(NpcDialogueRequest request) {
            throw new IllegalStateException("something unexpected");
        }
    }

    /** A generator that answers, but only after a long wait. */
    private static class SlowGenerator implements NpcDialogueGeneratorInterface {
        private final long sleepMillis;

        SlowGenerator(long sleepMillis) {
            this.sleepMillis = sleepMillis;
        }

        @Override
        public String generate(NpcDialogueRequest request) {
            try {
                Thread.sleep(sleepMillis);
            } catch (InterruptedException e) {
                // The fallback gave up on us and cancelled the wait.
                throw new NpcDialogueException("cancelled");
            }
            return "A very late reply.";
        }
    }

    private NpcDialogueRequest makeRequest() {
        return new NpcDialogueRequest("Vendor", "Blunt.", "unknown",
                "Day 1 of 7.", "Be rude", "She glares.");
    }

    @Test
    void usesTheFirstGeneratorWhenItWorks() {
        QuickGenerator llm = new QuickGenerator("A reply from the LLM.");
        QuickGenerator scripted = new QuickGenerator("She glares.");
        FallbackNpcDialogueGenerator generator = new FallbackNpcDialogueGenerator(llm, scripted, 2000);

        assertEquals("A reply from the LLM.", generator.generate(makeRequest()));
        assertEquals(0, scripted.timesAsked);
    }

    @Test
    void usesTheBackupWhenTheFirstGeneratorFails() {
        QuickGenerator scripted = new QuickGenerator("She glares.");
        FallbackNpcDialogueGenerator generator =
                new FallbackNpcDialogueGenerator(new BrokenGenerator(), scripted, 2000);

        assertEquals("She glares.", generator.generate(makeRequest()));
        assertEquals(1, scripted.timesAsked);
    }

    @Test
    void usesTheBackupWhenTheFirstGeneratorCrashesInAnUnexpectedWay() {
        QuickGenerator scripted = new QuickGenerator("She glares.");
        FallbackNpcDialogueGenerator generator =
                new FallbackNpcDialogueGenerator(new CrashingGenerator(), scripted, 2000);

        assertEquals("She glares.", generator.generate(makeRequest()));
    }

    @Test
    void usesTheBackupWhenTheFirstGeneratorIsTooSlow() {
        QuickGenerator scripted = new QuickGenerator("She glares.");
        // The slow generator needs 5 seconds but only gets 100 ms.
        FallbackNpcDialogueGenerator generator =
                new FallbackNpcDialogueGenerator(new SlowGenerator(5000), scripted, 100);

        long startedAt = System.currentTimeMillis();
        String reply = generator.generate(makeRequest());
        long waited = System.currentTimeMillis() - startedAt;

        assertEquals("She glares.", reply);
        // The whole point: the player is not kept waiting for the slow one.
        assertTrue(waited < 2000, "waited " + waited + " ms, which is far past the limit");
    }

    @Test
    void usesTheBackupWhenTheFirstGeneratorSaysNothing() {
        QuickGenerator scripted = new QuickGenerator("She glares.");
        FallbackNpcDialogueGenerator blank =
                new FallbackNpcDialogueGenerator(new QuickGenerator("   "), scripted, 2000);
        FallbackNpcDialogueGenerator missing =
                new FallbackNpcDialogueGenerator(new QuickGenerator(null), scripted, 2000);

        assertEquals("She glares.", blank.generate(makeRequest()));
        assertEquals("She glares.", missing.generate(makeRequest()));
    }

    @Test
    void keepsWorkingAfterAFailure() {
        // One bad reply must not break the generator for the next conversation.
        QuickGenerator scripted = new QuickGenerator("She glares.");
        FallbackNpcDialogueGenerator generator =
                new FallbackNpcDialogueGenerator(new SlowGenerator(5000), scripted, 50);

        assertEquals("She glares.", generator.generate(makeRequest()));
        assertEquals("She glares.", generator.generate(makeRequest()));
        assertEquals(2, scripted.timesAsked);
    }

    @Test
    void scriptedGeneratorSaysTheScriptedLine() {
        ScriptedNpcDialogueGenerator generator = new ScriptedNpcDialogueGenerator();

        assertEquals("She glares.", generator.generate(makeRequest()));
    }

    @Test
    void theLlmWithAScriptedBackupFallsBackToTheScriptedLine() {
        // The same pairing the game uses, with a broken LLM.
        FallbackNpcDialogueGenerator generator = new FallbackNpcDialogueGenerator(
                new BrokenGenerator(), new ScriptedNpcDialogueGenerator(), 2000);

        assertEquals("She glares.", generator.generate(makeRequest()));
    }
}

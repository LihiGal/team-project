package data_access;

import use_case.talk_to_npc.NpcDialogueGeneratorInterface;
import use_case.talk_to_npc.NpcDialogueRequest;

import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Tries one dialogue generator and, if that does not work out, quietly
 * uses another one instead.
 *
 * In the game the first one is the LLM and the backup is the scripted
 * generator. "Does not work out" means any of these:
 *   - it takes longer than the time limit (about 4 seconds in the game);
 *   - it throws an exception (no internet, bad key, a refusal, a reply
 *     that is not valid);
 *   - it comes back with nothing.
 *
 * This is the Decorator pattern: it is a dialogue generator that wraps
 * other dialogue generators, so the talk use case cannot tell the
 * difference and never has to think about the LLM being down.
 */
public class FallbackNpcDialogueGenerator implements NpcDialogueGeneratorInterface {

    private static final Logger LOGGER = Logger.getLogger(FallbackNpcDialogueGenerator.class.getName());

    private final NpcDialogueGeneratorInterface primary;
    private final NpcDialogueGeneratorInterface backup;
    private final long timeoutMillis;
    private final ExecutorService executor;

    /**
     * @param primary       the generator to try first (the LLM)
     * @param backup        the generator to use when the first one fails; it must always work
     * @param timeoutMillis how long the first one gets before we give up on it
     */
    public FallbackNpcDialogueGenerator(NpcDialogueGeneratorInterface primary,
                                        NpcDialogueGeneratorInterface backup,
                                        long timeoutMillis) {
        this.primary = primary;
        this.backup = backup;
        this.timeoutMillis = timeoutMillis;

        // The first generator runs on its own thread so that we can stop
        // waiting for it when the time is up. The threads are "daemon"
        // threads so a stuck request can never keep the game from closing.
        this.executor = Executors.newCachedThreadPool(new ThreadFactory() {
            @Override
            public Thread newThread(Runnable task) {
                Thread thread = new Thread(task, "npc-dialogue");
                thread.setDaemon(true);
                return thread;
            }
        });
    }

    @Override
    public String generate(final NpcDialogueRequest request) {
        Future<String> future = executor.submit(new Callable<String>() {
            @Override
            public String call() {
                return primary.generate(request);
            }
        });

        try {
            String reply = future.get(timeoutMillis, TimeUnit.MILLISECONDS);
            if (reply == null || reply.trim().isEmpty()) {
                return useBackup(request, "it came back with an empty reply");
            }
            return reply;
        } catch (TimeoutException e) {
            // Stop the request we are no longer waiting for.
            future.cancel(true);
            return useBackup(request, "it took longer than " + timeoutMillis + " ms");
        } catch (ExecutionException e) {
            // The first generator threw something. The real reason is the cause.
            return useBackup(request, String.valueOf(e.getCause().getMessage()));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return useBackup(request, "the wait was interrupted");
        }
    }

    private String useBackup(NpcDialogueRequest request, String reason) {
        // The player never sees this. It is for whoever is running the
        // game and wondering why the characters sound scripted.
        LOGGER.log(Level.INFO, "Using the scripted line for {0} because {1}.",
                new Object[] {request.getNpcName(), reason});
        return backup.generate(request);
    }
}

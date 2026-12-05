package data_access;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.IOException;

/**
 * Finds the API key for the LLM, if the person running the game has one.
 *
 * It looks in two places, in this order:
 *   1. an environment variable called LLM_API_KEY;
 *   2. a file called .env in the folder the game is run from, with a
 *      line like LLM_API_KEY=your-key-here.
 *
 * The .env file is git-ignored, so a key can never be committed by
 * accident. If there is no key anywhere, that is fine: the game just
 * uses the scripted dialogue.
 */
public class LlmApiKey {

    public static final String VARIABLE_NAME = "LLM_API_KEY";
    public static final String ENV_FILE_NAME = ".env";

    /** @return the key, or null if none has been set up */
    public static String find() {
        return find(System.getenv(VARIABLE_NAME), new File(ENV_FILE_NAME));
    }

    /**
     * The same search as find(), but with the two places passed in so
     * that tests do not depend on the real environment.
     */
    static String find(String fromEnvironment, File envFile) {
        String key = clean(fromEnvironment);
        if (key != null) {
            return key;
        }
        return readFromEnvFile(envFile);
    }

    /**
     * Reads the key out of a .env file.
     *
     * @return the key, or null if the file is missing, cannot be read,
     *         or has no LLM_API_KEY line with a value
     */
    static String readFromEnvFile(File envFile) {
        if (envFile == null || !envFile.isFile()) {
            return null;
        }

        try {
            BufferedReader reader = new BufferedReader(new FileReader(envFile));
            String key = null;
            String line = reader.readLine();
            while (line != null) {
                line = line.trim();
                // Lines starting with # are comments.
                if (!line.startsWith("#") && line.startsWith(VARIABLE_NAME + "=")) {
                    key = clean(line.substring(VARIABLE_NAME.length() + 1));
                }
                line = reader.readLine();
            }
            reader.close();
            return key;
        } catch (IOException e) {
            // A .env file we cannot read is treated the same as no file.
            return null;
        }
    }

    /**
     * Tidies up a key: trims spaces and removes quotes around it.
     *
     * @return the key, or null if there is nothing left
     */
    private static String clean(String value) {
        if (value == null) {
            return null;
        }
        String key = value.trim();
        // People often write KEY="abc" in .env files, so drop the quotes.
        if (key.length() >= 2 && key.startsWith("\"") && key.endsWith("\"")) {
            key = key.substring(1, key.length() - 1).trim();
        }
        if (key.isEmpty()) {
            return null;
        }
        return key;
    }
}

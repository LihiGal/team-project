package data_access;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class LlmApiKeyTest {

    /** JUnit makes this empty folder before each test and deletes it afterwards. */
    @TempDir
    File folder;

    /** Writes a pretend .env file with these contents. */
    private File writeEnvFile(String contents) throws IOException {
        File file = new File(folder, ".env");
        FileWriter writer = new FileWriter(file);
        writer.write(contents);
        writer.close();
        return file;
    }

    @Test
    void readsTheKeyFromTheEnvFile() throws IOException {
        File file = writeEnvFile("LLM_API_KEY=abc123\n");

        assertEquals("abc123", LlmApiKey.readFromEnvFile(file));
    }

    @Test
    void ignoresCommentsBlankLinesAndOtherSettings() throws IOException {
        File file = writeEnvFile("# my settings\n\nSOMETHING_ELSE=nope\nLLM_API_KEY=abc123\n");

        assertEquals("abc123", LlmApiKey.readFromEnvFile(file));
    }

    @Test
    void aCommentedOutKeyDoesNotCount() throws IOException {
        File file = writeEnvFile("# LLM_API_KEY=abc123\n");

        assertNull(LlmApiKey.readFromEnvFile(file));
    }

    @Test
    void removesSpacesAndQuotesAroundTheKey() throws IOException {
        File file = writeEnvFile("  LLM_API_KEY=  \"abc123\"  \n");

        assertEquals("abc123", LlmApiKey.readFromEnvFile(file));
    }

    @Test
    void anEmptyKeyCountsAsNoKey() throws IOException {
        // This is what .env looks like right after copying .env.example.
        File file = writeEnvFile("LLM_API_KEY=\n");

        assertNull(LlmApiKey.readFromEnvFile(file));
    }

    @Test
    void aMissingFileGivesNoKey() {
        assertNull(LlmApiKey.readFromEnvFile(new File(folder, "does_not_exist.env")));
        assertNull(LlmApiKey.readFromEnvFile(null));
    }

    @Test
    void theEnvironmentVariableWinsOverTheFile() throws IOException {
        File file = writeEnvFile("LLM_API_KEY=from_file\n");

        assertEquals("from_environment", LlmApiKey.find("from_environment", file));
    }

    @Test
    void theFileIsUsedWhenTheEnvironmentVariableIsMissingOrBlank() throws IOException {
        File file = writeEnvFile("LLM_API_KEY=from_file\n");

        assertEquals("from_file", LlmApiKey.find(null, file));
        assertEquals("from_file", LlmApiKey.find("   ", file));
    }

    @Test
    void thereIsNoKeyWhenNeitherPlaceHasOne() {
        assertNull(LlmApiKey.find(null, new File(folder, "does_not_exist.env")));
    }
}

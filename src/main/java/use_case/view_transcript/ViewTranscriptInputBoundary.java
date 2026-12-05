package use_case.view_transcript;

import java.util.UUID;

public interface ViewTranscriptInputBoundary {
    void viewCurrent();
    void view(UUID runId);
    void listPastRuns();
}

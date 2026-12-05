package use_case.view_transcript;

import entity.RunSummary;
import java.util.List;

public interface ViewTranscriptOutputBoundary {
    void prepareTranscriptView(TranscriptOutputData output);
    void preparePastRunsView(List<RunSummary> runs);
    void prepareFailView(String message);
}

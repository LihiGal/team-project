package interface_adapter.transcript;

import use_case.view_transcript.ViewTranscriptInputBoundary;

import java.util.UUID;

public final class ViewTranscriptController {
    private final ViewTranscriptInputBoundary interactor;

    public ViewTranscriptController(ViewTranscriptInputBoundary interactor) {
        this.interactor = interactor;
    }

    public void viewCurrent() { interactor.viewCurrent(); }
    public void view(UUID runId) { interactor.view(runId); }
    public void listPastRuns() { interactor.listPastRuns(); }
}

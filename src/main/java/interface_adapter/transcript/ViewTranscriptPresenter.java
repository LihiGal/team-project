package interface_adapter.transcript;

import entity.RunSummary;
import interface_adapter.ViewManagerModel;
import use_case.view_transcript.TranscriptOutputData;
import use_case.view_transcript.ViewTranscriptOutputBoundary;

import java.util.List;

public final class ViewTranscriptPresenter implements ViewTranscriptOutputBoundary {
    private final TranscriptViewModel transcript;
    private final PastRunsViewModel pastRuns;
    private final ViewManagerModel views;

    public ViewTranscriptPresenter(TranscriptViewModel transcript, PastRunsViewModel pastRuns,
                                   ViewManagerModel views) {
        this.transcript = transcript;
        this.pastRuns = pastRuns;
        this.views = views;
    }

    @Override
    public void prepareTranscriptView(TranscriptOutputData output) {
        transcript.setState(new TranscriptState(output.summary(), output.daySummaries(),
                output.events(), ""));
        transcript.firePropertyChanged();
        views.setState(transcript.getViewName());
        views.firePropertyChanged();
    }

    @Override
    public void preparePastRunsView(List<RunSummary> runs) {
        pastRuns.setState(List.copyOf(runs));
        pastRuns.firePropertyChanged();
    }

    @Override
    public void prepareFailView(String message) {
        transcript.setState(new TranscriptState(transcript.getState().summary(),
                transcript.getState().daySummaries(), transcript.getState().events(), message));
        transcript.firePropertyChanged(TranscriptViewModel.ERROR_PROPERTY);
    }
}

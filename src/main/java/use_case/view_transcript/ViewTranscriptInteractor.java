package use_case.view_transcript;

import entity.GameState;
import entity.RunSummary;
import use_case.GamePersistenceException;
import use_case.GameStateDataAccessInterface;
import use_case.TranscriptDataAccessInterface;

import java.util.UUID;
import java.util.function.Supplier;

/** Loads the current or an archived run and presents its transcript data. */
public final class ViewTranscriptInteractor implements ViewTranscriptInputBoundary {
    private final GameStateDataAccessInterface currentGame;
    private final TranscriptDataAccessInterface transcripts;
    private final ViewTranscriptOutputBoundary presenter;
    private final Supplier<String> username;

    public ViewTranscriptInteractor(GameStateDataAccessInterface currentGame,
                                   TranscriptDataAccessInterface transcripts,
                                   ViewTranscriptOutputBoundary presenter,
                                   Supplier<String> username) {
        this.currentGame = currentGame;
        this.transcripts = transcripts;
        this.presenter = presenter;
        this.username = username;
    }

    @Override
    public void viewCurrent() {
        GameState game = currentGame.getGameState();
        if (game == null) {
            presenter.prepareFailView("Start or load a game before viewing its transcript.");
            return;
        }
        presenter.prepareTranscriptView(new TranscriptOutputData(RunSummary.from(game),
                game.getDaySummaries(), game.getEventLog()));
    }

    @Override
    public void view(UUID runId) {
        String account = username.get();
        if (account == null || account.isBlank()) {
            presenter.prepareFailView("Sign in to view past runs.");
            return;
        }
        if (runId == null) {
            presenter.prepareFailView("Select a past run first.");
            return;
        }
        try {
            TranscriptDataAccessInterface.TranscriptData data =
                    transcripts.readTranscript(account, runId);
            if (data == null) {
                presenter.prepareFailView("That past run is no longer available.");
                return;
            }
            presenter.prepareTranscriptView(new TranscriptOutputData(data.summary(),
                    data.daySummaries(), data.events()));
        } catch (GamePersistenceException e) {
            presenter.prepareFailView("Couldn't load that transcript.");
        }
    }

    @Override
    public void listPastRuns() {
        String account = username.get();
        if (account == null || account.isBlank()) {
            presenter.prepareFailView("Sign in to view past runs.");
            return;
        }
        try {
            presenter.preparePastRunsView(transcripts.listFinishedRuns(account));
        } catch (GamePersistenceException e) {
            presenter.prepareFailView("Couldn't list past runs.");
        }
    }
}

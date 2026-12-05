package use_case;

import entity.DaySummary;
import entity.EventRecord;
import entity.RunSummary;

import java.util.List;
import java.util.UUID;

/** Reads completed-run metadata and transcript rows. */
public interface TranscriptDataAccessInterface {
    List<RunSummary> listFinishedRuns(String username) throws GamePersistenceException;
    TranscriptData readTranscript(String username, UUID runId) throws GamePersistenceException;

    record TranscriptData(RunSummary summary, List<DaySummary> daySummaries,
                          List<EventRecord> events) {
        public TranscriptData {
            daySummaries = List.copyOf(daySummaries);
            events = List.copyOf(events);
        }
    }
}

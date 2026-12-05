package interface_adapter.transcript;

import entity.DaySummary;
import entity.EventRecord;
import entity.RunSummary;

import java.util.List;

public record TranscriptState(RunSummary summary, List<DaySummary> daySummaries,
                              List<EventRecord> events, String errorMessage) {
    public TranscriptState {
        daySummaries = List.copyOf(daySummaries);
        events = List.copyOf(events);
    }

    public static TranscriptState empty() {
        return new TranscriptState(null, List.of(), List.of(), "");
    }
}

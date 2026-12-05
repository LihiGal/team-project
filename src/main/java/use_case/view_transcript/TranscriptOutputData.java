package use_case.view_transcript;

import entity.DaySummary;
import entity.EventRecord;
import entity.RunSummary;

import java.util.List;

public record TranscriptOutputData(RunSummary summary, List<DaySummary> daySummaries,
                                  List<EventRecord> events) {
    public TranscriptOutputData {
        daySummaries = List.copyOf(daySummaries);
        events = List.copyOf(events);
    }
}

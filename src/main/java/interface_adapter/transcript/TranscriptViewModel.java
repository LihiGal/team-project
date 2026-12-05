package interface_adapter.transcript;

import interface_adapter.ViewModel;

public final class TranscriptViewModel extends ViewModel<TranscriptState> {
    public static final String ERROR_PROPERTY = "error";

    public TranscriptViewModel() {
        super("transcript");
        setState(TranscriptState.empty());
    }
}

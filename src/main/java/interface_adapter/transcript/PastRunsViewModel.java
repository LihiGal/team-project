package interface_adapter.transcript;

import entity.RunSummary;
import interface_adapter.ViewModel;

import java.util.List;

public final class PastRunsViewModel extends ViewModel<List<RunSummary>> {
    public PastRunsViewModel() {
        super("past runs");
        setState(List.of());
    }
}

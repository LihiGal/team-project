package use_case.collect_item;
public interface CollectItemOutputBoundary {
    void prepareSuccessView(CollectItemOutputData output);
    void prepareFailView(String message);
}

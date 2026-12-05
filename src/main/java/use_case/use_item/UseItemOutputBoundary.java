package use_case.use_item;
public interface UseItemOutputBoundary {
    void prepareSuccessView(UseItemOutputData output);
    void prepareFailView(String message);
}

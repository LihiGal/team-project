package use_case.collect_item;
public interface CollectItemInputBoundary {
    void execute(CollectItemInputData input);
    void lookAround();
}

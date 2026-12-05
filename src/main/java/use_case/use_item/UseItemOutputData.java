package use_case.use_item;
import entity.GameStatus;
import java.util.List;
public record UseItemOutputData(String message, int energy, int sanity, int academicSurvival,
                                int money, GameStatus status, List<String> inventoryItemIds) {
    public UseItemOutputData(String message, int energy, int sanity, int academicSurvival,
                             int money, GameStatus status) {
        this(message, energy, sanity, academicSurvival, money, status, List.of());
    }
}

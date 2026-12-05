package entity;

import java.util.UUID;
import java.util.HashSet;
import java.util.Set;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Everything about one game in progress. apply(Outcome) is the single place
 * where an action changes the game, so every rule (clamping, losing, and
 * later time blocks, weather and end of day) is written exactly once.
 */
public class GameState {

    public static final int TOTAL_DAYS = 7;
    public static final String START_LOCATION_ID = "residence";
    public static final int TIME_BLOCK_PER_DAY = 3;
    /** Energy it costs to walk to another building, before weather. */
    public static final int BASE_TRAVEL_ENERGY = 5;

    private final UUID runId;
    private int day;
    private final Player player;
    private String currentLocationId;
    private GameStatus status;
    private int remainingTimeBlocks;
    private final Inventory inventory;
    private final Set<String> pickedUpToday;
    private final List<EventRecord> eventLog;
    private final List<DaySummary> daySummaries;

    public GameState(int day, Player player, String currentLocationId) {
        this(UUID.randomUUID(), day, player, currentLocationId, GameStatus.IN_PROGRESS);
    }

    public GameState(UUID runId, int day, Player player, String currentLocationId, GameStatus status){
        this(runId, day, player, currentLocationId, status, TIME_BLOCK_PER_DAY);
    }

    public GameState(UUID runId, int day, Player player, String currentLocationId, GameStatus status, int remainingTimeBlocks) {
        this(runId, day, player, currentLocationId, status, remainingTimeBlocks,
                new Inventory(), new HashSet<String>(), new ArrayList<EventRecord>(),
                new ArrayList<DaySummary>());
    }

    public GameState(UUID runId, int day, Player player, String currentLocationId, GameStatus status,
                     int remainingTimeBlocks, Inventory inventory, Set<String> pickedUpToday) {
        this(runId, day, player, currentLocationId, status, remainingTimeBlocks, inventory,
                pickedUpToday, new ArrayList<EventRecord>(), new ArrayList<DaySummary>());
    }

    public GameState(UUID runId, int day, Player player, String currentLocationId, GameStatus status,
                     int remainingTimeBlocks, Inventory inventory, Set<String> pickedUpToday,
                     List<EventRecord> eventLog, List<DaySummary> daySummaries) {
        this.runId = runId;
        this.day = day;
        this.player = player;
        this.currentLocationId = currentLocationId;
        this.status = status;
        this.remainingTimeBlocks = remainingTimeBlocks;
        this.inventory = inventory == null ? new Inventory() : inventory;
        this.pickedUpToday = pickedUpToday == null ? new HashSet<String>() : new HashSet<>(pickedUpToday);
        this.eventLog = eventLog == null ? new ArrayList<EventRecord>() : new ArrayList<>(eventLog);
        this.daySummaries = daySummaries == null ? new ArrayList<DaySummary>() : new ArrayList<>(daySummaries);
    }

    /** A new game: Day 1, starting stats, at the Residence. */
    public static GameState startNew() {
        return new GameState(1, Player.createNew(), START_LOCATION_ID);
    }

    /**
     * Applies an action's result to the game and returns the new status.
     * Later stories extend the body (time blocks, items, weather, end of day);
     * the signature stays the same so callers never change.
     */
    public GameStatus apply(Outcome outcome) {
        if (status == GameStatus.WON || status == GameStatus.LOST) {
            return status;
        }
        player.applyEffects(outcome.getEffects());
        eventLog.add(new EventRecord(day, outcome.getSource(), outcome.getMessage(), outcome.getEffects()));
        inventory.addAll(outcome.getItemsGained());
        for (String itemId : outcome.getItemsLost()) {
            inventory.remove(itemId);
        }
        if (outcome.getNewLocationId() != null) {
            currentLocationId = outcome.getNewLocationId();
        }
        if (player.isOutOfStat()) {
            status = GameStatus.LOST;
            return status;
        }
        remainingTimeBlocks = Math.max(0, remainingTimeBlocks - outcome.getTimeBlocksUsed());
        if(remainingTimeBlocks == 0){
            return startNextDay();
        }
        return status;
    }

    public GameStatus startNextDay(){
        if (status != GameStatus.IN_PROGRESS){
            return status;
        }

        if (player.isOutOfStat()){
            status = GameStatus.LOST;
            return status;
        }

        player.applyEffects(new StatEffects(20, 0, 0 , 0));
        recordDaySummary();
        eventLog.add(new EventRecord(day, "end_day", "You ended the day and recovered 20 Energy.",
                new StatEffects(20, 0, 0, 0)));

        if (day >= TOTAL_DAYS){
            if (player.getAcademicSurvival() >= 60){
                status = GameStatus.WON;
            }else{
                status = GameStatus.LOST;
            }
            return status;
        }

        day++;
        remainingTimeBlocks = TIME_BLOCK_PER_DAY;
        currentLocationId = START_LOCATION_ID;
        pickedUpToday.clear();

        return status;
      }

    public int getDay() {
        return day;
    }

    public UUID getRunId() {
        return runId;
    }

    public Player getPlayer() {
        return player;
    }

    public String getCurrentLocationId() {
        return currentLocationId;
    }

    public GameStatus getStatus() {
        return status;
    }

    public int getRemainingTimeBlocks(){return remainingTimeBlocks;}

    public Inventory getInventory() { return inventory; }

    public Set<String> getPickedUpToday() {
        return java.util.Collections.unmodifiableSet(pickedUpToday);
    }

    public void markPickedUpToday(String itemId) { pickedUpToday.add(itemId); }

    public List<EventRecord> getEventLog() {
        return Collections.unmodifiableList(eventLog);
    }

    public List<DaySummary> getDaySummaries() {
        return Collections.unmodifiableList(daySummaries);
    }

    private void recordDaySummary() {
        for (DaySummary summary : daySummaries) {
            if (summary.day() == day) return;
        }
        daySummaries.add(new DaySummary(day, "–", player.getEnergy(), player.getSanity(),
                player.getAcademicSurvival(), player.getMoney()));
    }

    /** Energy it costs to walk to another building today. Story 9 scales this by the weather. */
    public int travelEnergyCost() {
        return BASE_TRAVEL_ENERGY;
    }
}

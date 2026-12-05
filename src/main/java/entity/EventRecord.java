package entity;

/** One outcome that changed the game during a run. */
public record EventRecord(int day, String source, String message, StatEffects effects) {
    public EventRecord {
        source = source == null || source.isBlank() ? "gameplay" : source;
        message = message == null ? "" : message;
        effects = effects == null ? StatEffects.NONE : effects;
    }
}

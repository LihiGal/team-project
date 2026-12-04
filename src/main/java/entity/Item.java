package entity;

/** A data-defined item that can be collected and used by the player. */
public final class Item {
    private final String id;
    private final String name;
    private final String description;
    private final StatEffects instantEffects;

    public Item(String id, String name, String description, StatEffects instantEffects) {
        this.id = id;
        this.name = name;
        this.description = description;
        this.instantEffects = instantEffects;
    }

    public String getId() { return id; }
    public String getName() { return name; }
    public String getDescription() { return description; }
    public StatEffects getInstantEffects() { return instantEffects; }
}

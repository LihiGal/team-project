package data_access;

import entity.Item;
import entity.StatEffects;
import org.json.JSONArray;
import org.json.JSONObject;
import use_case.ItemDataAccessInterface;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Reads the data-driven item definitions from a classpath JSON resource. */
public final class JsonItemDataAccessObject implements ItemDataAccessInterface {
    private final Map<String, Item> items = new LinkedHashMap<>();

    public JsonItemDataAccessObject(String fileName) {
        try (InputStream stream = getClass().getClassLoader().getResourceAsStream(fileName)) {
            if (stream == null) throw new IllegalStateException("Could not find item file: " + fileName);
            JSONObject root = new JSONObject(new String(stream.readAllBytes(), StandardCharsets.UTF_8));
            JSONArray array = root.getJSONArray("items");
            for (int i = 0; i < array.length(); i++) {
                JSONObject json = array.getJSONObject(i);
                String id = json.getString("id");
                if (items.put(id, new Item(id, json.getString("name"),
                        json.optString("description", ""), new StatEffects(
                        json.optInt("energy", 0), json.optInt("sanity", 0),
                        json.optInt("academic", 0), json.optInt("money", 0)))) != null) {
                    throw new IllegalStateException("Duplicate item: " + id);
                }
            }
        } catch (IOException e) {
            throw new IllegalStateException("Could not read item file: " + fileName, e);
        }
    }

    @Override public Item getItem(String itemId) { return items.get(itemId); }
    @Override public List<Item> getAllItems() { return new ArrayList<>(items.values()); }
}

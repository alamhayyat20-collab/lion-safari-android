package com.mamalion.kingapps;

import android.content.SharedPreferences;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

final class OperationStore {
    static final int BAY_COUNT = 4;
    private static final String DATA = "operations";

    enum Branch {
        MAMA_LION("Mama Lion"), LION_KING("Lion King");
        final String label;
        Branch(String label) { this.label = label; }
    }

    enum Stage {
        WAITING("Menunggu"), WASHING("Sedang cuci"), DRYING("Pengeringan"),
        READY("Siap"), HANDED_OVER("Diserah");

        final String label;
        Stage(String label) { this.label = label; }
        boolean usesBay() { return this == WASHING || this == DRYING; }
    }

    record Order(String code, String plate, String service, Stage stage, int bay,
                 long createdAt, long updatedAt) {}
    record Task(String id, String title, String assignee, boolean done) {}

    private final SharedPreferences prefs;
    private JSONObject state;

    OperationStore(SharedPreferences prefs) throws JSONException {
        this.prefs = prefs;
        state = new JSONObject(prefs.getString(DATA, "{}"));
    }

    List<Order> orders(Branch branch) {
        JSONArray rows = array(state, branch, "orders");
        List<Order> orders = new ArrayList<>();
        for (int i = 0; i < rows.length(); i++) {
            JSONObject row = rows.optJSONObject(i);
            orders.add(new Order(row.optString("code"), row.optString("plate"), row.optString("service"),
                    Stage.valueOf(row.optString("stage")), row.optInt("bay"),
                    row.optLong("createdAt"), row.optLong("updatedAt")));
        }
        return orders;
    }

    List<Task> tasks(Branch branch) {
        JSONArray rows = array(state, branch, "tasks");
        List<Task> tasks = new ArrayList<>();
        for (int i = 0; i < rows.length(); i++) {
            JSONObject row = rows.optJSONObject(i);
            tasks.add(new Task(row.optString("id"), row.optString("title"),
                    row.optString("assignee"), row.optBoolean("done")));
        }
        return tasks;
    }

    String register(Branch branch, String plate, String service) throws JSONException {
        if (plate.isEmpty() || service.isEmpty() || plate.length() > 24 || service.length() > 80) {
            throw new IllegalArgumentException("Isi nombor plat dan nama servis.");
        }
        List<Order> orders = orders(branch);
        if (orders.stream().anyMatch(order ->
                order.plate().equals(plate) && order.stage() != Stage.HANDED_OVER)) {
            throw new IllegalArgumentException("Kenderaan ini masih dalam giliran.");
        }
        List<String> activeCodes = new ArrayList<>();
        for (Order order : orders) {
            activeCodes.add(order.code());
        }
        String token;
        do {
            token = UUID.randomUUID().toString().substring(0, 8);
        } while (activeCodes.contains(token));
        long now = System.currentTimeMillis();
        JSONObject copy = new JSONObject(state.toString());
        editableArray(copy, branch, "orders").put(new JSONObject()
                .put("code", token).put("plate", plate).put("service", service)
                .put("stage", Stage.WAITING.name()).put("bay", 0)
                .put("createdAt", now).put("updatedAt", now));
        save(copy);
        return token;
    }

    void advance(Branch branch, String code, Stage expected, int selectedBay) throws JSONException {
        JSONObject copy = new JSONObject(state.toString());
        JSONArray rows = editableArray(copy, branch, "orders");
        JSONObject target = find(rows, "code", code);
        Stage current = Stage.valueOf(target.getString("stage"));
        if (current != expected) {
            throw new IllegalArgumentException("Status telah berubah. Muat semula paparan.");
        }
        Stage next = switch (current) {
            case WAITING -> Stage.WASHING;
            case WASHING -> Stage.DRYING;
            case DRYING -> Stage.READY;
            case READY -> Stage.HANDED_OVER;
            case HANDED_OVER -> throw new IllegalArgumentException("Kenderaan sudah diserah.");
        };
        if (current == Stage.WAITING) {
            if (!availableBays(branch).contains(selectedBay)) {
                throw new IllegalArgumentException("Petak tidak tersedia. Pilih petak lain.");
            }
            target.put("bay", selectedBay);
        }
        target.put("stage", next.name()).put("updatedAt", System.currentTimeMillis());
        save(copy);
    }

    List<Integer> availableBays(Branch branch) {
        List<Integer> available = new ArrayList<>();
        List<Order> orders = orders(branch);
        for (int bay = 1; bay <= BAY_COUNT; bay++) {
            int number = bay;
            if (orders.stream().noneMatch(order -> order.stage().usesBay() && order.bay() == number)) {
                available.add(bay);
            }
        }
        return available;
    }

    void addTask(Branch branch, String title, String assignee) throws JSONException {
        if (title.isEmpty() || assignee.isEmpty() || title.length() > 120 || assignee.length() > 60) {
            throw new IllegalArgumentException("Isi tugasan dan nama staf.");
        }
        JSONObject copy = new JSONObject(state.toString());
        editableArray(copy, branch, "tasks").put(new JSONObject().put("id", UUID.randomUUID().toString())
                .put("title", title).put("assignee", assignee).put("done", false));
        save(copy);
    }

    void completeTask(Branch branch, String id) throws JSONException {
        JSONObject copy = new JSONObject(state.toString());
        find(editableArray(copy, branch, "tasks"), "id", id).put("done", true);
        save(copy);
    }

    private void save(JSONObject copy) {
        if (!prefs.edit().putString(DATA, copy.toString()).commit()) {
            throw new IllegalStateException("Data tidak dapat disimpan pada peranti ini.");
        }
        state = copy;
    }

    private static JSONArray array(JSONObject root, Branch branch, String key) {
        JSONObject value = root.optJSONObject(branch.name());
        JSONArray rows = value == null ? null : value.optJSONArray(key);
        return rows == null ? new JSONArray() : rows;
    }

    private static JSONArray editableArray(JSONObject root, Branch branch, String key) throws JSONException {
        JSONObject value = root.optJSONObject(branch.name());
        if (value == null) {
            value = new JSONObject();
            root.put(branch.name(), value);
        }
        JSONArray rows = value.optJSONArray(key);
        if (rows == null) {
            rows = new JSONArray();
            value.put(key, rows);
        }
        return rows;
    }

    private static JSONObject find(JSONArray rows, String key, String value) throws JSONException {
        for (int i = 0; i < rows.length(); i++) {
            JSONObject row = rows.getJSONObject(i);
            if (value.equals(row.optString(key))) {
                return row;
            }
        }
        throw new IllegalArgumentException("Rekod tidak ditemui.");
    }
}

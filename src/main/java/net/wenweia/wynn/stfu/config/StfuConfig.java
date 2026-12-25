package net.wenweia.wynn.stfu.config;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
import net.wenweia.wynn.stfu.util.JsonFile;

/** The settings, in {@code wynn-stfu.json}. Every change is saved at once. */
public final class StfuConfig {

    private static final String DEFAULT_REPLY =
            "Hello! My apologies for not responding, I am recording at the moment. This message is"
                    + " automated";

    /** The longest answer that fits in one /msg, whoever it goes to. */
    public static final int MAX_REPLY = 235;

    /** The longest name an account can have. */
    public static final int MAX_NAME = 16;

    /** Room for about a hundred names. */
    public static final int MAX_CUSTOM_LIST = 2000;

    private static final Pattern BETWEEN_NAMES = Pattern.compile("\\W+");

    private static final class Data {
        Map<String, Boolean> rows = new LinkedHashMap<>();
        Map<String, Map<String, Boolean>> mixes = new HashMap<>();
        String reply = DEFAULT_REPLY;
        String mainName = "";
        String customList = "";
    }

    private static StfuConfig current = new StfuConfig(null, new Data());

    private final JsonFile<Data> file;
    private final Data data;
    private final List<Runnable> listeners = new ArrayList<>();

    /** The names in {@link Data#customList}, in lower case. */
    private Set<String> customNames;

    private StfuConfig(JsonFile<Data> file, Data data) {
        this.file = file;
        this.data = data;
        if (data.rows == null) data.rows = new LinkedHashMap<>();
        if (data.mixes == null) data.mixes = new HashMap<>();
        if (data.reply == null) data.reply = DEFAULT_REPLY;
        if (data.mainName == null) data.mainName = "";
        if (data.customList == null) data.customList = "";
        customNames = namesIn(data.customList);
    }

    /** The settings in use: all defaults, and never saved, until {@link #load} has run. */
    public static StfuConfig current() {
        return current;
    }

    public static StfuConfig load(Path path) {
        JsonFile<Data> file = new JsonFile<>(path, Data.class, Data::new);
        current = new StfuConfig(file, file.load());
        return current;
    }

    /** Runs {@code listener} after any row changes. */
    public void onRowsChanged(Runnable listener) {
        listeners.add(listener);
    }

    public boolean isOn(Toggle row) {
        return data.rows.getOrDefault(row.id, row.onByDefault);
    }

    public void set(Toggle row, boolean on) {
        setAll(List.of(row), on ? List.of(row) : List.of());
    }

    public void flip(Toggle row) {
        set(row, !isOn(row));
    }

    /** Turns the rows in {@code on} on and the rest of {@code rows} off, as one change. */
    void setAll(Collection<Toggle> rows, Collection<Toggle> on) {
        for (Toggle row : rows) data.rows.put(row.id, on.contains(row));
        save();
        listeners.forEach(Runnable::run);
    }

    /** The rows that were on the last time {@code group} was a mix; empty if it never was. */
    List<Toggle> mix(ToggleGroup group) {
        Map<String, Boolean> mix = data.mixes.get(group.name());
        if (mix == null) return List.of();
        // An update can add rows that the mix does not have.
        return group.rows().stream()
                .filter(row -> mix.getOrDefault(row.id, row.onByDefault))
                .toList();
    }

    void rememberMix(ToggleGroup group) {
        Map<String, Boolean> mix = new HashMap<>();
        for (Toggle row : group.rows()) mix.put(row.id, isOn(row));
        data.mixes.put(group.name(), mix);
    }

    /** The automatic answer to a hidden direct message. Blank means none. */
    public String reply() {
        return data.reply;
    }

    public void setReply(String reply) {
        data.reply = reply;
        save();
    }

    /** The name of the account to be disguised as. Blank means none yet. */
    public String mainName() {
        return data.mainName;
    }

    public void setMainName(String name) {
        data.mainName = name.strip();
        save();
    }

    /** The names of players who always get past the filters, as typed. */
    public String customList() {
        return data.customList;
    }

    /** Anything that cannot be in a name separates two of them. */
    public void setCustomList(String names) {
        data.customList = names;
        customNames = namesIn(names);
        save();
    }

    /** Whether {@code name}, a real name, is one of those players. */
    public boolean isOnCustomList(String name) {
        return customNames.contains(name.toLowerCase(Locale.ROOT));
    }

    private static Set<String> namesIn(String text) {
        return Set.copyOf(List.of(BETWEEN_NAMES.split(text.toLowerCase(Locale.ROOT))));
    }

    private void save() {
        if (file != null) file.save(data);
    }
}

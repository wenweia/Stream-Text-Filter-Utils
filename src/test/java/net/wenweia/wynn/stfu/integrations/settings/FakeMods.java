package net.wenweia.wynn.stfu.integrations.settings;

import java.util.HashMap;
import java.util.Map;
import java.util.stream.Collectors;

/** Other mods' settings. Those in the table start with a value that STFU has to change. */
final class FakeMods implements OtherMods {

    final Map<String, FakeSetting> settings = new HashMap<>();

    static final class FakeSetting implements Setting {
        private final String initial;
        private String value;
        boolean userEdited;

        FakeSetting(String initial) {
            this.initial = initial;
            this.value = initial;
        }

        @Override
        public String value() {
            return value;
        }

        @Override
        public boolean userEdited() {
            return userEdited;
        }

        @Override
        public void set(String value) {
            this.value = value;
            userEdited = true;
        }

        @Override
        public void reset() {
            value = initial;
            userEdited = false;
        }
    }

    FakeMods() {
        for (BorrowedSettings.Loan loan : BorrowedSettings.TABLE) {
            settings.put(loan.setting(), new FakeSetting("not " + loan.value()));
        }
    }

    /** One that you have set yourself, which is what most mods say of all of theirs. */
    void add(String id, String value) {
        FakeSetting setting = new FakeSetting("the default");
        setting.set(value);
        settings.put(id, setting);
    }

    Map<String, String> values() {
        return settings.entrySet().stream()
                .collect(Collectors.toMap(Map.Entry::getKey, entry -> entry.getValue().value));
    }

    @Override
    public boolean ready() {
        return true;
    }

    @Override
    public Setting find(String id) {
        return settings.get(id);
    }

    @Override
    public void save() {}
}

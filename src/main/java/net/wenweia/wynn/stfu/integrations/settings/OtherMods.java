package net.wenweia.wynn.stfu.integrations.settings;

/** The settings of the mods that {@link BorrowedSettings} borrows from. */
public interface OtherMods {

    /** One setting, with its values as text. */
    interface Setting {

        String value();

        /**
         * Whether the player changed it, so that it is not simply the default. Most mods do not say,
         * and always write every setting to their file.
         */
        default boolean userEdited() {
            return true;
        }

        void set(String value);

        /** Back to the default, as if the player had never changed it. For one that says so. */
        default void reset() {
            throw new UnsupportedOperationException();
        }
    }

    /** Whether the settings have loaded. */
    boolean ready();

    /** The setting {@code id}, or null if there is none, or its mod is not installed. */
    Setting find(String id);

    void save();
}

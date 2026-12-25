package net.wenweia.wynn.stfu.domain.identity;

import com.wynntils.utils.mc.McUtils;
import java.util.Collection;
import java.util.function.Supplier;

/** Compares player names, which differ in case between Wynncraft's own messages. */
public final class Names {

    /** The account's name, because there is no player on the title screen. */
    private static Supplier<String> me = () -> McUtils.mc().getUser().getName();

    private Names() {}

    /** Tests run without a game, and so without an account. */
    public static void setMe(String name) {
        me = () -> name;
    }

    /** Your own real name. */
    public static String me() {
        return me.get();
    }

    /** Whether {@code name}, which may be null, is your own real name. */
    public static boolean isMe(String name) {
        return name != null && name.equalsIgnoreCase(me());
    }

    public static boolean contains(Collection<String> names, String name) {
        for (String each : names) {
            if (each.equalsIgnoreCase(name)) return true;
        }
        return false;
    }
}

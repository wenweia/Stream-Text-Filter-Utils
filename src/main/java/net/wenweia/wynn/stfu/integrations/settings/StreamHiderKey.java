package net.wenweia.wynn.stfu.integrations.settings;

import com.mojang.blaze3d.platform.InputConstants;
import net.wenweia.wynn.stfu.util.LogOnce;
import net.wenweia.wynn.stfu.util.SavedState;

/**
 * The key that switches Stream Hider on and off, which is F10 unless changed. Pressed by accident, it
 * shows your viewers the account you play on. So STFU takes it off a Stream Hider that is new, once.
 * A key you set in Stream Hider after that stays, and so does that of a Stream Hider that was there
 * before STFU.
 */
public final class StreamHiderKey {

    private static final String SETTING = InstalledMods.STREAM_HIDER + ".toggleKey";

    private StreamHiderKey() {}

    /**
     * Remembers a Stream Hider that is new. Call it early in the start: after a crash later in it,
     * Stream Hider is no longer new.
     */
    public static void rememberIfNew(SavedState state) {
        if (state.streamHiderIsNew || !EarlyCheck.streamHiderIsNew()) return;
        state.streamHiderIsNew = true;
        state.save();
    }

    /** Takes the key off if that is still to be done. */
    public static void takeOff(OtherMods mods, SavedState state) {
        if (state.streamHiderSeen) return;
        OtherMods.Setting key = mods.find(SETTING);
        if (key == null) return;
        if (state.streamHiderIsNew
                && !LogOnce.check(
                        "Taking the key off Stream Hider",
                        () -> {
                            key.set(InputConstants.UNKNOWN.getName());
                            return true;
                        })) {
            return;
        }
        state.streamHiderSeen = true;
        state.save();
    }
}

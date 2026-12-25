package net.wenweia.wynn.stfu.integrations.settings;

import com.wynntils.core.consumers.features.Configurable;
import com.wynntils.features.chat.MessageFilterFeature;
import com.wynntils.features.redirects.ChatRedirectFeature;
import com.wynntils.features.wynntils.BetaWarningFeature;
import com.wynntils.features.wynntils.UpdatesFeature;
import com.wynntils.features.wynntils.WynntilsHintMessagesFeature;
import com.wynntils.models.worlds.event.WorldStateEvent;
import com.wynntils.models.worlds.type.WorldState;
import com.wynntils.overlays.minimap.CoordinatesOverlay;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import java.util.function.Supplier;
import net.neoforged.bus.api.SubscribeEvent;
import net.wenweia.wynn.stfu.config.RowNotes;
import net.wenweia.wynn.stfu.config.StfuConfig;
import net.wenweia.wynn.stfu.config.Toggle;
import net.wenweia.wynn.stfu.config.TooltipText;
import net.wenweia.wynn.stfu.util.LogOnce;
import net.wenweia.wynn.stfu.util.SavedState;
import net.wenweia.wynn.stfu.util.SavedState.Original;

/**
 * Rows that work through a setting of another mod. While such a row is on, STFU changes the setting,
 * and it gives your own value back when the row goes off or the game closes. So removing STFU leaves
 * nothing changed. If the game crashes, the next start sorts it out.
 *
 * <p>Your value is saved before the first change, and saved values are never overwritten. A setting
 * that no longer has STFU's value was changed by you since, and is left alone.</p>
 */
public final class BorrowedSettings {

    /** A setting to change to {@code value} while any of {@code rows} is active. */
    public record Loan(String setting, String value, Set<Toggle> rows) {}

    private static final String PET_CHAT = InstalledMods.HIDE_PETS + ".hidePetChat";
    private static final String PETS = InstalledMods.HIDE_PETS + ".hidePets";

    /** Stream Hider's settings for coordinates in any text, and for those in F3. */
    static final String TEXT_COORDINATES = InstalledMods.STREAM_HIDER + ".hideCoordinates";

    static final String F3_COORDINATES = InstalledMods.STREAM_HIDER + ".hideDebugLocation";

    /** A new row that Wynntils can already do is one line here. */
    static final List<Loan> TABLE =
            List.of(
                    // Stops the pop-ups. Without that feature these are chat lines, which
                    // LinePatterns has too.
                    redirect("loginAnnouncements", Toggle.LOGIN_ANNOUNCEMENTS),
                    redirect("guildBank", Toggle.GUILD_BANK),
                    redirect("guildRewards", Toggle.GUILD_REWARDS),
                    // Off, its pop-ups become chat lines again, and the late gate hides those.
                    new Loan(
                            wynntils(ChatRedirectFeature.class, "userEnabled"),
                            "false",
                            Set.of(Toggle.DISABLE_ALL)),
                    filter("hideLevelUp", Toggle.LEVEL_UPS),
                    filter("hidePartyFinder", Toggle.PARTY_FINDER),
                    filter("userEnabled", Toggle.LEVEL_UPS, Toggle.PARTY_FINDER),
                    motd(wynntils(WynntilsHintMessagesFeature.class, "userEnabled")),
                    motd(wynntils(BetaWarningFeature.class, "userEnabled")),
                    motd(wynntils(UpdatesFeature.class, "updateReminder")),
                    motd(InstalledMods.VETSMOD + ".printMOTD"),
                    // Pop-ups in the corner. OneConfig has no switch for all of them.
                    motd(InstalledMods.STREAM_HIDER + ".notifyToggles"),
                    motd(InstalledMods.ONE_CONFIG + ".profileSwitchToast"),
                    new Loan(PET_CHAT, "true", Set.of(Toggle.PET_CHAT)),
                    new Loan(PETS, "true", Set.of(Toggle.HIDE_PETS)),
                    // Written in symbols that Stream Hider does not recognise.
                    coordinates(wynntils(CoordinatesOverlay.class, "userEnabled"), "false"),
                    coordinates(TEXT_COORDINATES, "true"),
                    coordinates(F3_COORDINATES, "true"),
                    // It hides nothing while it is off.
                    coordinates(InstalledMods.STREAM_HIDER + ".activation", "ALWAYS"),
                    coordinates(InstalledMods.STREAM_HIDER + ".enabled", "true"));

    static String wynntils(Class<? extends Configurable> owner, String field) {
        return owner.getSimpleName() + "." + field;
    }

    private static Loan redirect(String field, Toggle row) {
        return new Loan(wynntils(ChatRedirectFeature.class, field), "hide", Set.of(row));
    }

    private static Loan filter(String field, Toggle... rows) {
        return new Loan(wynntils(MessageFilterFeature.class, field), "true", Set.of(rows));
    }

    private static Loan motd(String setting) {
        return new Loan(setting, "false", Set.of(Toggle.MOD_MOTDS, Toggle.DISABLE_ALL));
    }

    private static Loan coordinates(String setting, String value) {
        return new Loan(setting, value, Set.of(Toggle.HIDE_COORDINATES));
    }

    private final OtherMods mods;
    private final SavedState state;
    private final Supplier<List<Loan>> extraLoans;

    /** The last answer of {@link #extraLoans}. */
    private List<Loan> extra = List.of();

    /** Whether the settings need another look. */
    private boolean stale = true;

    /** {@code extraLoans} gives the loans that are not always the same, so are not in the table. */
    public BorrowedSettings(OtherMods mods, SavedState state, Supplier<List<Loan>> extraLoans) {
        this.mods = mods;
        this.state = state;
        this.extraLoans = extraLoans;
        StfuConfig.current().onRowsChanged(() -> stale = true);
        lockWithout(PET_CHAT, Toggle.PET_CHAT);
        lockWithout(PETS, Toggle.HIDE_PETS);
        RowNotes.register(
                Toggle.HIDE_COORDINATES,
                () ->
                        mods.find(TEXT_COORDINATES) != null
                                ? null
                                : RowNotes.modsMissing(List.of("Stream Hider"), false)
                                        + " Coordinates in chat, F3, etc. still show.");
    }

    /** Locks {@code row} while Wynncraft Hide Pets, which does all its work, is not there. */
    private void lockWithout(String setting, Toggle row) {
        RowNotes.registerLock(
                row,
                () -> {
                    OtherMods.Setting found = mods.find(setting);
                    if (found == null) {
                        return RowNotes.modsMissing(List.of("Wynncraft Hide Pets"), true);
                    }
                    boolean readable =
                            LogOnce.check(
                                    "Reading " + setting,
                                    () -> {
                                        found.value();
                                        return true;
                                    });
                    return readable
                            ? null
                            : TooltipText.disabled(
                                    "STFU cannot reach this setting of Wynncraft Hide Pets.");
                });
    }

    /** Another Wynntils profile, for one, changes settings without a word. */
    @SubscribeEvent
    public void onWorldState(WorldStateEvent event) {
        if (event.getNewState() == WorldState.WORLD) stale = true;
    }

    /** Applies changed rows, once the other mods have loaded. Call it every tick. */
    public void tick() {
        if (!mods.ready()) return;
        List<Loan> now = extraLoans.get();
        if (!stale && now.equals(extra)) return;
        extra = now;
        stale = false;
        apply(Toggle::isActive);
    }

    /** Gives every setting back. Call it when the game closes. */
    public void giveAllBack() {
        if (mods.ready()) apply(row -> false);
    }

    private void apply(Predicate<Toggle> isActive) {
        Map<String, String> wanted = new LinkedHashMap<>();
        List<Loan> loans = new ArrayList<>(TABLE);
        loans.addAll(extra);
        for (Loan loan : loans) {
            if (loan.rows().stream().anyMatch(isActive)) wanted.put(loan.setting(), loan.value());
        }
        // Those first, so that a skin that replaces another is there before the other one goes.
        Set<String> all = new LinkedHashSet<>(wanted.keySet());
        all.addAll(state.borrowed.keySet());
        boolean anySaved = false;
        for (String id : all) {
            anySaved |= LogOnce.check("Changing " + id, () -> apply(id, wanted.get(id)));
        }
        if (!anySaved) return;
        // The other mods first: a value given back but still listed as borrowed does no harm.
        mods.save();
        state.save();
    }

    /** Null {@code wanted} gives the setting back. Returns whether there is anything to save. */
    private boolean apply(String id, String wanted) {
        OtherMods.Setting setting = mods.find(id);
        if (setting == null) return false;
        Original original = state.borrowed.get(id);
        String value = setting.value();
        if (wanted == null) {
            if (value.equals(original.applied())) {
                if (original.userEdited()) setting.set(original.value());
                else setting.reset();
            }
            state.borrowed.remove(id);
        } else if (value.equals(wanted)
                && (original == null || wanted.equals(original.applied()))) {
            return false;
        } else if (original == null) {
            state.borrowed.put(id, new Original(value, setting.userEdited(), wanted));
            state.save();
            setting.set(wanted);
        } else if (List.of(original.value(), original.applied(), wanted).contains(value)) {
            // Another profile of that mod came into use, or STFU now wants something else. If it
            // already has that, the game crashed before this was saved.
            state.borrowed.put(id, new Original(original.value(), original.userEdited(), wanted));
            setting.set(wanted);
        } else {
            return false;
        }
        return true;
    }
}

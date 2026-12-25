package net.wenweia.wynn.stfu.integrations.settings;

import static net.minecraft.world.entity.player.PlayerModelType.SLIM;
import static net.minecraft.world.entity.player.PlayerModelType.WIDE;

import com.wynntils.features.embellishments.WynntilsCosmeticsFeature;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;
import java.util.function.LongSupplier;
import java.util.function.Predicate;
import java.util.function.Supplier;
import net.minecraft.world.entity.player.PlayerModelType;
import net.wenweia.wynn.stfu.config.RowNotes;
import net.wenweia.wynn.stfu.config.StfuConfig;
import net.wenweia.wynn.stfu.config.Toggle;
import net.wenweia.wynn.stfu.domain.access.SavedRanks;
import net.wenweia.wynn.stfu.domain.identity.Accounts;
import net.wenweia.wynn.stfu.domain.identity.Accounts.Look;
import net.wenweia.wynn.stfu.domain.identity.Names;
import net.wenweia.wynn.stfu.integrations.settings.BorrowedSettings.Loan;
import net.wenweia.wynn.stfu.util.LogOnce;
import net.wenweia.wynn.stfu.util.Question;
import net.wenweia.wynn.stfu.util.SavedState;

/**
 * Shows your main account in place of the one you play on, if it has the Media rank. Stream Hider
 * swaps the name and skin overrides the skin and cape, both only on your screen. With only one of
 * them, it does that one's part. This says which settings {@link BorrowedSettings} has to change.
 */
public final class Disguise {

    /** Wynntils draws capes of its own, which would be this account's. */
    static final String WYNNTILS_CAPE =
            BorrowedSettings.wynntils(WynntilsCosmeticsFeature.class, "renderOwnCape");

    private static final Toggle ROW = Toggle.DISGUISE;

    /** The value of a file of skin overrides that is not there. */
    private static final String NO_FILE = "";

    /** How long a name has to stay the same before it counts as fully typed, in milliseconds. */
    private static final long TYPED_AFTER = TimeUnit.SECONDS.toMillis(1);

    /** How long an answer of {@link #isInPlace} counts, as it reads files. The screen asks often. */
    private static final long CHECKED_FOR = 250;

    private final OtherMods mods;
    private final Supplier<String> account;
    private final SavedState state;
    private final SavedRanks ranks;
    private final Question<Look> looks;
    private final Question<String> wynncraftRanks;
    private final LongSupplier clock;

    private final boolean hasStreamHider;
    private final boolean hasSkinOverrides;

    /** Which mods are missing and what that means, or null while both are installed. */
    private final String missing;

    private String typed = StfuConfig.current().mainName();
    private long typedAt;

    /** Your main's name, once it is fully typed. */
    private String main = typed;

    /**
     * The last main that had the rank, or null. It stays on screen while another one is looked up, so
     * that viewers never see this account in between. It is also saved, so that the next start does
     * not have to wait for Mojang.
     */
    private Look shown;

    private boolean inPlace;
    private long checkedAt = -CHECKED_FOR;

    /**
     * {@code account} is the id of the account in use. {@code lookOf} takes a name, and {@code
     * rankOf} an id.
     */
    public Disguise(
            OtherMods mods,
            Predicate<String> isInstalled,
            Supplier<String> account,
            SavedState state,
            SavedRanks ranks,
            Function<String, CompletableFuture<Look>> lookOf,
            Function<String, CompletableFuture<String>> rankOf,
            LongSupplier clock) {
        this.mods = mods;
        this.account = account;
        this.state = state;
        this.ranks = ranks;
        this.looks = new Question<>(lookOf, clock);
        this.wynncraftRanks = new Question<>(rankOf, clock);
        this.clock = clock;
        hasStreamHider = isInstalled.test(InstalledMods.STREAM_HIDER);
        hasSkinOverrides = isInstalled.test(InstalledMods.SKIN_OVERRIDES);
        missing = missing();
        if (isMain(state.main) && isKnownMedia()) shown = state.main;
        RowNotes.registerLock(ROW, () -> hasStreamHider || hasSkinOverrides ? null : missing);
        RowNotes.register(
                ROW,
                () -> {
                    String problem = problem();
                    return problem == null ? missing : problem;
                });
    }

    private String missing() {
        if (hasStreamHider && hasSkinOverrides) return null;
        if (hasStreamHider) {
            return RowNotes.modsMissing(List.of("skin overrides"), false)
                    + " Viewers see a default skin instead of your main's.";
        }
        if (hasSkinOverrides) {
            return RowNotes.modsMissing(List.of("Stream Hider"), false)
                    + " Viewers still see this account's name.";
        }
        return RowNotes.modsMissing(List.of("Stream Hider", "skin overrides"), true);
    }

    /** What to borrow now. */
    public List<Loan> loans() {
        followTyping();
        if (!hasStreamHider && !hasSkinOverrides || !ROW.isActive()) return List.of();
        if (main.isEmpty() || Names.isMe(main)) return List.of();
        Look found = looks.about(main);
        if (found != null && !found.equals(shown) && hasTheRank(found)) {
            shown = found;
            state.main = found;
            state.save();
        }
        if (shown == null) return List.of();
        List<Loan> loans = loansFor(shown);
        if (hasStreamHider && !Toggle.HIDE_COORDINATES.isActive()) {
            // Once on, Stream Hider would hide these too. They have a row of their own.
            loans.add(new Loan(BorrowedSettings.TEXT_COORDINATES, "false", Set.of(ROW)));
            loans.add(new Loan(BorrowedSettings.F3_COORDINATES, "false", Set.of(ROW)));
        }
        return loans;
    }

    private List<Loan> loansFor(Look main) {
        List<Loan> loans = new ArrayList<>();
        loans.add(new Loan(WYNNTILS_CAPE, "false", Set.of(ROW)));
        if (hasStreamHider) addName(loans, main);
        if (hasSkinOverrides) addLook(loans, main);
        return loans;
    }

    private void addName(List<Loan> loans, Look main) {
        loans.add(streamHider("enabled", "true"));
        loans.add(streamHider("activation", "ALWAYS"));
        loans.add(streamHider("nameMode", "CUSTOM"));
        loans.add(streamHider("customName", main.name()));
        // Its default skin has no cape, so nothing of this account shows. Its third choice, REAL,
        // would put this account's own skin back over the one from skin overrides.
        loans.add(streamHider("ownSkin", hasSkinOverrides ? "OFF" : "DEFAULT"));
    }

    private void addLook(List<Loan> loans, Look main) {
        // The picture itself. Told to copy an account, skin overrides goes on showing the old skin
        // if it has not fetched the new one by the time it looks.
        loans.add(skin(main.shape(), main.skin()));
        // Of two files for one account, it takes whichever it reads last.
        loans.add(skin(main.shape() == WIDE ? SLIM : WIDE, NO_FILE));
        loans.add(override("skin_overrides/%s.txt", NO_FILE));
        if (main.cape() == null) {
            // skin overrides can change a cape, but not take it off.
            loans.add(loan(InstalledMods.MINECRAFT, "cape", "false"));
        } else {
            loans.add(override("cape_overrides/%s.png", main.cape()));
            loans.add(override("cape_overrides/%s.txt", NO_FILE));
        }
    }

    private Loan skin(PlayerModelType shape, String picture) {
        return override("skin_overrides/%s." + shape.getSerializedName() + ".png", picture);
    }

    private static Loan streamHider(String setting, String value) {
        return loan(InstalledMods.STREAM_HIDER, setting, value);
    }

    private Loan override(String path, String content) {
        return loan(InstalledMods.SKIN_OVERRIDES, path.formatted(account.get()), content);
    }

    private static Loan loan(String mod, String setting, String value) {
        return new Loan(mod + "." + setting, value, Set.of(ROW));
    }

    private void followTyping() {
        String now = StfuConfig.current().mainName();
        if (!now.equals(typed)) {
            typed = now;
            typedAt = clock.getAsLong();
        } else if (!now.equals(main) && clock.getAsLong() - typedAt >= TYPED_AFTER) {
            main = now;
        }
    }

    private boolean isMain(Look look) {
        return look != null && look.name().equalsIgnoreCase(main);
    }

    private boolean isKnownMedia() {
        return ranks.has(main, Toggle.ALLOW_MEDIA);
    }

    /**
     * Whether your main has the Media rank, as far as STFU knows. It asks Wynncraft only if it does
     * not remember that. {@code found} is what Mojang said about your main.
     */
    private boolean hasTheRank(Look found) {
        if (isKnownMedia()) return true;
        String rank = wynncraftRanks.about(found.id().toString());
        if (!Accounts.MEDIA.equals(rank)) return false;
        ranks.learn(main, Toggle.ALLOW_MEDIA);
        return true;
    }

    /** Why your viewers do not see your main now, or null if they do or the row is off. */
    private String problem() {
        if (!ROW.isActive() || !typed.equals(main) || !mods.ready()) return null;
        if (main.isEmpty()) return "Type your main's name below.";
        if (Names.isMe(main)) return "You're already on that account.";
        if (isMain(shown)) {
            return isInPlace() ? null : "Not fully disguised. Toggle to retry.";
        }
        Look found = looks.about(main);
        if (looks.failed()) return "Couldn't find " + main + ".";
        if (found == null || hasTheRank(found)) return lookingUp();
        if (wynncraftRanks.about(found.id().toString()) != null) {
            return main + " isn't a Media account.";
        }
        return wynncraftRanks.failed() ? "Couldn't check " + main + "'s rank." : lookingUp();
    }

    private String lookingUp() {
        return "Looking up " + main + "...";
    }

    /** Whether every setting still has the value that the disguise needs. */
    private boolean isInPlace() {
        long now = clock.getAsLong();
        if (now - checkedAt >= CHECKED_FOR) {
            checkedAt = now;
            inPlace =
                    LogOnce.check(
                            "Checking the disguise",
                            () -> loansFor(shown).stream().allMatch(this::isApplied));
        }
        return inPlace;
    }

    private boolean isApplied(Loan loan) {
        OtherMods.Setting setting = mods.find(loan.setting());
        return setting != null && setting.value().equals(loan.value());
    }
}

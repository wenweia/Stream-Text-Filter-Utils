package net.wenweia.wynn.stfu.gameplay;

import com.wynntils.core.components.Managers;
import com.wynntils.core.components.Models;
import it.unimi.dsi.fastutil.ints.Int2BooleanMap;
import it.unimi.dsi.fastutil.ints.Int2BooleanOpenHashMap;
import java.util.function.Predicate;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.world.entity.Entity;
import net.wenweia.wynn.stfu.config.Toggle;
import net.wenweia.wynn.stfu.util.LogOnce;

/** Leaves other players undrawn. They are still there to click or bump into. */
public final class PlayerHider {

    private static PlayerHider current;

    private final Predicate<String> allowed;

    /** Answers since the last tick, by entity id. The game asks several times for each frame. */
    private final Int2BooleanMap answers = new Int2BooleanOpenHashMap();

    /** {@code allowed} says whether a player with this name is never hidden. */
    public PlayerHider(Predicate<String> allowed) {
        this.allowed = allowed;
        current = this;
    }

    /** Whether to leave {@code entity} undrawn. The mixin asks this. */
    public static boolean hides(Entity entity) {
        if (current == null || !Toggle.HIDE_PLAYERS.isActive()) return false;
        return LogOnce.check(
                "Hiding a player",
                () ->
                        current.answers.computeIfAbsent(
                                entity.getId(), id -> current.decide(entity)));
    }

    /** Forgets every answer, so that a changed row or a new friend counts. Call it every tick. */
    public void tick() {
        answers.clear();
    }

    private boolean decide(Entity entity) {
        if (!Managers.Connection.onServer()) return false;
        if (entity instanceof RemotePlayer player) return isHidden(player);
        if (!entity.isPassenger() && !entity.isVehicle()) return false;

        // A mount goes with its rider, and floating text with the player that carries it.
        boolean hidden = false;
        for (Entity other : entity.getRootVehicle().getSelfAndPassengers().toList()) {
            if (other instanceof LocalPlayer) return false;
            if (other instanceof RemotePlayer player && !isHidden(player)) return false;
            hidden |= other instanceof RemotePlayer;
        }
        return hidden;
    }

    /**
     * Only the players on your world. Ghosts have a row of their own, and characters like those in
     * the character menu are left alone.
     */
    private boolean isHidden(RemotePlayer player) {
        return Models.Player.isLocalPlayer(player) && !allowed.test(player.getGameProfile().name());
    }
}

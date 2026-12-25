package net.wenweia.wynn.stfu.gameplay;

import com.wynntils.handlers.actionbar.event.ActionBarRenderEvent;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.wenweia.wynn.stfu.config.Toggle;

/**
 * Leaves out Wynncraft's own coordinates. They come back when Wynntils' are switched off, which is
 * what this row does through {@code BorrowedSettings}.
 */
public final class CoordinateHider {

    /** After Wynntils, which decides the same thing. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onActionBarRender(ActionBarRenderEvent event) {
        if (Toggle.HIDE_COORDINATES.isActive()) event.setRenderCoordinates(false);
    }
}

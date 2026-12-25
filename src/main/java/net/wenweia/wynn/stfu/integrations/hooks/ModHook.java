package net.wenweia.wynn.stfu.integrations.hooks;

import net.wenweia.wynn.stfu.chat.ChatLine;
import net.wenweia.wynn.stfu.config.Toggle;

/** Knows the lines that another mod writes, or has Wynncraft send. */
interface ModHook {

    /** The row that hides {@code line}, or null if the line is not this mod's. */
    Toggle classify(ChatLine line);
}

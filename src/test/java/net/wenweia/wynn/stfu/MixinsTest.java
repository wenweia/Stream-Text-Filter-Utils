package net.wenweia.wynn.stfu;

import org.junit.jupiter.api.Test;

class MixinsTest {

    /** Loading a class applies its mixins. Nothing before that, not even the build, checks them. */
    @Test
    void theyFitTheGame() throws ClassNotFoundException {
        ClassLoader game = getClass().getClassLoader();
        Class.forName("net.minecraft.client.gui.components.ChatComponent", false, game);
        Class.forName("net.minecraft.client.renderer.entity.EntityRenderDispatcher", false, game);
    }
}

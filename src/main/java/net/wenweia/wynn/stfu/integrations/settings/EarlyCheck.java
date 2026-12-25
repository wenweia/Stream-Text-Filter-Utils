package net.wenweia.wynn.stfu.integrations.settings;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.entrypoint.PreLaunchEntrypoint;

/**
 * Looks whether Stream Hider has settings, before it can start and write them. They are in the
 * folder of the OneConfig profile in use, which is {@code config} without one.
 */
public final class EarlyCheck implements PreLaunchEntrypoint {

    private static boolean streamHiderIsNew;

    @Override
    public void onPreLaunch() {
        FabricLoader game = FabricLoader.getInstance();
        List<File> folders = new ArrayList<>(List.of(game.getConfigDir().toFile()));
        File[] profiles = game.getGameDir().resolve("profiles").toFile().listFiles();
        if (profiles != null) folders.addAll(List.of(profiles));
        streamHiderIsNew =
                folders.stream().noneMatch(folder -> new File(folder, "streamhider.json").exists());
    }

    /** Whether Stream Hider never ran before in this game folder. */
    static boolean streamHiderIsNew() {
        return streamHiderIsNew;
    }
}

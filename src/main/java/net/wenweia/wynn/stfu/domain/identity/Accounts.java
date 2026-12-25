package net.wenweia.wynn.stfu.domain.identity;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.authlib.GameProfile;
import com.mojang.authlib.minecraft.MinecraftProfileTexture;
import com.mojang.authlib.minecraft.MinecraftProfileTextures;
import com.mojang.authlib.yggdrasil.ProfileResult;
import com.mojang.authlib.yggdrasil.response.NameAndId;
import com.wynntils.core.components.Managers;
import com.wynntils.core.net.UrlId;
import com.wynntils.utils.mc.McUtils;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.net.URI;
import java.net.URLConnection;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.server.Services;
import net.minecraft.util.Util;
import net.minecraft.world.entity.player.PlayerModelType;
import net.minecraft.world.entity.player.PlayerSkin;

/** Looks up accounts that need not be online, and who is in a guild. */
public final class Accounts {

    /** What {@link #rankOf} gives for someone with the Media rank. */
    public static final String MEDIA = "Media";

    private static final int TIMEOUT = (int) TimeUnit.SECONDS.toMillis(10);

    /** Far more than a skin or cape has, in bytes. */
    private static final int MOST_OF_A_PICTURE = 1 << 20;

    /**
     * What an account is called and looks like. The pictures are Latin-1 text, and {@code cape} is
     * null if it has none. {@code SavedState} keeps one, so these names are also in its file.
     */
    public record Look(UUID id, String name, PlayerModelType shape, String skin, String cape) {}

    private Accounts() {}

    /** Asks Mojang about the account called {@code name}. Gives null if there is none. */
    public static CompletableFuture<Look> lookOf(String name) {
        Services mojang = McUtils.mc().services();
        return CompletableFuture.supplyAsync(
                () -> {
                    UUID id =
                            mojang.profileRepository()
                                    .findProfileByName(name)
                                    .map(NameAndId::id)
                                    .orElse(null);
                    ProfileResult found =
                            id == null ? null : mojang.sessionService().fetchProfile(id, true);
                    if (found == null) return null;
                    try {
                        return lookOf(
                                found.profile(),
                                mojang.sessionService().getTextures(found.profile()));
                    } catch (IOException e) {
                        throw new UncheckedIOException(e);
                    }
                },
                Util.nonCriticalIoPool());
    }

    private static Look lookOf(GameProfile account, MinecraftProfileTextures textures)
            throws IOException {
        String cape = textures.cape() == null ? null : download(textures.cape());
        MinecraftProfileTexture skin = textures.skin();
        if (skin != null) {
            return new Look(
                    account.id(),
                    account.name(),
                    PlayerModelType.byLegacyServicesName(skin.getMetadata("model")),
                    download(skin),
                    cape);
        }
        // Whoever never chose a skin has one of the game's own.
        PlayerSkin standard = DefaultPlayerSkin.get(account.id());
        try (InputStream picture =
                McUtils.mc().getResourceManager().open(standard.body().texturePath())) {
            return new Look(account.id(), account.name(), standard.model(), textOf(picture), cape);
        }
    }

    private static String download(MinecraftProfileTexture texture) throws IOException {
        // Mojang still gives plain http addresses, though its server has both.
        String address = texture.getUrl().replaceFirst("^http:", "https:");
        URLConnection connection =
                URI.create(address).toURL().openConnection(McUtils.mc().getProxy());
        connection.setConnectTimeout(TIMEOUT);
        connection.setReadTimeout(TIMEOUT);
        try (InputStream picture = connection.getInputStream()) {
            return textOf(picture);
        }
    }

    private static String textOf(InputStream picture) throws IOException {
        return new String(picture.readNBytes(MOST_OF_A_PICTURE), StandardCharsets.ISO_8859_1);
    }

    /**
     * Asks Wynncraft for the rank of the account with this id, such as {@code Media}. Gives null if
     * it does not say. Players can hide most of their record, but not their rank, so this reads
     * nothing else. Wynntils' {@code Models.Player.getPlayer} reads all of it, and fails if a part is
     * hidden.
     */
    public static CompletableFuture<String> rankOf(String id) {
        return ask(UrlId.DATA_WYNNCRAFT_PLAYER, "username", id)
                .thenApply(player -> player.has("rank") ? player.get("rank").getAsString() : null);
    }

    /**
     * Asks Wynncraft for the names of everyone in the guild called {@code guild}. Wynntils' {@code
     * Models.Guild.getGuild} reads much more about each of them, and fails if any of it is missing.
     */
    public static CompletableFuture<List<String>> membersOf(String guild) {
        return ask(UrlId.DATA_WYNNCRAFT_GUILD, "name", guild).thenApply(Accounts::namesIn);
    }

    /** A guild lists its members by rank, next to how many there are. */
    static List<String> namesIn(JsonObject guild) {
        List<String> names = new ArrayList<>();
        for (JsonElement rank : guild.getAsJsonObject("members").asMap().values()) {
            if (rank.isJsonObject()) names.addAll(rank.getAsJsonObject().keySet());
        }
        return names;
    }

    private static CompletableFuture<JsonObject> ask(UrlId what, String argument, String value) {
        CompletableFuture<JsonObject> answer = new CompletableFuture<>();
        Managers.Net.callApi(what, Map.of(argument, value))
                .handleJsonObject(answer::complete, answer::completeExceptionally);
        return answer;
    }
}

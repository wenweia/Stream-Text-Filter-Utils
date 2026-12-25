package net.wenweia.wynn.stfu.integrations.settings;

import com.mojang.blaze3d.platform.InputConstants;
import com.wynntils.core.components.Managers;
import com.wynntils.core.consumers.features.Configurable;
import com.wynntils.core.persisted.config.Config;
import com.wynntils.utils.EnumUtils;
import com.wynntils.utils.mc.McUtils;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.world.entity.player.PlayerModelPart;
import net.wenweia.wynn.stfu.util.LogOnce;

/**
 * The settings of the real mods. Wynntils' are named {@code <feature or overlay class>.<field>}, and
 * those of a mod that is optional, or of Minecraft, {@code <mod id>.<name>}.
 */
public final class InstalledMods implements OtherMods {

    static final String VETSMOD = "vetsmod";
    static final String STREAM_HIDER = "streamhider";
    static final String ONE_CONFIG = "oneconfig";
    static final String SKIN_OVERRIDES = "skin_overrides";
    static final String HIDE_PETS = "wynnhidepet";
    static final String MINECRAFT = "minecraft";

    private static final Pattern OVERRIDE_FILE =
            Pattern.compile("(?:skin|cape)_overrides/[\\w-]+(?:\\.wide|\\.slim)?\\.(?:png|txt)");

    private static boolean isInstalled(String mod) {
        return FabricLoader.getInstance().isModLoaded(mod);
    }

    /** Wynntils loads its features and their settings together, after the game has started. */
    @Override
    public boolean ready() {
        return !Managers.Feature.getFeatures().isEmpty();
    }

    @Override
    public Setting find(String id) {
        String owner = id.substring(0, id.indexOf('.'));
        String name = id.substring(owner.length() + 1);
        return switch (owner) {
            case VETSMOD -> isInstalled(owner) ? new VetsmodFlag(name) : null;
            case STREAM_HIDER -> isInstalled(owner) ? findInStreamHider(name) : null;
            case ONE_CONFIG -> isInstalled(owner) ? new OneConfigOption(owner, name) : null;
            case SKIN_OVERRIDES ->
                    isInstalled(owner) && isOverrideFile(name) ? new OverrideFile(name) : null;
            case HIDE_PETS -> isInstalled(owner) ? new HidePetsOption(name) : null;
            case MINECRAFT -> new CapeOption();
            default -> findInWynntils(owner, name);
        };
    }

    /**
     * Whether {@code path} is a file of skin overrides. STFU's state file says what to give back,
     * and may be from someone else, such as with a modpack. It must not name any other file.
     */
    static boolean isOverrideFile(String path) {
        return OVERRIDE_FILE.matcher(path).matches();
    }

    private static Setting findInStreamHider(String name) {
        return name.equals("toggleKey")
                ? new StreamHiderKeybind()
                : new OneConfigOption(STREAM_HIDER, name);
    }

    private static Setting findInWynntils(String owner, String name) {
        List<Configurable> owners =
                Stream.<Configurable>concat(
                                Managers.Feature.getFeatures().stream(),
                                Managers.Overlay.getOverlays().stream())
                        .toList();
        for (Configurable found : owners) {
            if (!found.getClass().getSimpleName().equals(owner)) continue;
            Optional<Config<?>> config = found.getConfigOptionFromString(name);
            if (config.isPresent()) return new WynntilsConfig<>(config.get());
        }
        LogOnce.warn("Wynntils no longer has the setting " + owner + "." + name);
        return null;
    }

    /** The rest is saved as soon as it is set. */
    @Override
    public void save() {
        Managers.Config.saveConfig();
        for (String mod : List.of(STREAM_HIDER, ONE_CONFIG)) {
            if (!isInstalled(mod)) continue;
            LogOnce.guard("Saving the settings of " + mod, () -> OneConfigOption.save(mod));
        }
    }

    private record WynntilsConfig<T>(Config<T> config) implements Setting {

        @Override
        public String value() {
            T value = config.get();
            return value instanceof Enum<?> constant
                    ? EnumUtils.toJsonFormat(constant)
                    : String.valueOf(value);
        }

        /** {@code /feature} changes a setting without marking it as edited. */
        @Override
        public boolean userEdited() {
            return config.valueChanged();
        }

        @Override
        public void set(String text) {
            T value = config.tryParseStringValue(text);
            // Setting null would reset it.
            if (value == null) throw new IllegalArgumentException("Wynntils cannot read " + text);
            config.setValue(value instanceof Boolean flag ? shared(flag) : value);
        }

        /** Wynntils reads a new object, but its overlays only switch off for Java's own FALSE. */
        @SuppressWarnings("unchecked")
        private T shared(Boolean flag) {
            return (T) Boolean.valueOf(flag.booleanValue());
        }

        @Override
        public void reset() {
            config.reset();
        }
    }

    /** Calls into a mod that is optional, so that its classes have to be found by name. */
    private interface Reflection {
        Object run() throws ReflectiveOperationException;

        static Object call(String mod, Reflection body) {
            try {
                return body.run();
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException(mod + "'s settings cannot be reached", e);
            }
        }
    }

    /** The name of the method that gets or sets {@code setting}, as Kotlin makes it. */
    private static String accessor(String verb, String setting) {
        return verb + Character.toUpperCase(setting.charAt(0)) + setting.substring(1);
    }

    /**
     * A yes-or-no setting of Wynncraft Hide Pets, which keeps them with Cloth Config. There was no
     * version of it for Minecraft 26.4 yet, so this goes by the one for 1.21.11.
     */
    private record HidePetsOption(String name) implements Setting {

        private static Object callHolder(String method) {
            return Reflection.call(
                    HIDE_PETS,
                    () -> {
                        Class<?> settings = Class.forName("dev.ilgax.wynnhidepet.ModConfig");
                        Object holder =
                                Class.forName("me.shedaniel.autoconfig.AutoConfig")
                                        .getMethod("getConfigHolder", Class.class)
                                        .invoke(null, settings);
                        return Class.forName("me.shedaniel.autoconfig.ConfigHolder")
                                .getMethod(method)
                                .invoke(holder);
                    });
        }

        @Override
        public String value() {
            Object settings = callHolder("getConfig");
            return String.valueOf(
                    Reflection.call(
                            HIDE_PETS,
                            () ->
                                    settings.getClass()
                                            .getMethod(accessor("get", name))
                                            .invoke(settings)));
        }

        @Override
        public void set(String value) {
            Object settings = callHolder("getConfig");
            Reflection.call(
                    HIDE_PETS,
                    () ->
                            settings.getClass()
                                    .getMethod(accessor("set", name), boolean.class)
                                    .invoke(settings, Boolean.valueOf(value)));
            callHolder("save");
        }
    }

    /** A yes-or-no setting of vetsmod. */
    private record VetsmodFlag(String key) implements Setting {

        private static Object call(String method, Class<?>[] types, Object... arguments) {
            return Reflection.call(
                    VETSMOD,
                    () ->
                            Class.forName("org.wynnvets.config.VetsConfig")
                                    .getMethod(method, types)
                                    .invoke(null, arguments));
        }

        @Override
        public String value() {
            return String.valueOf(call("get", new Class<?>[] {String.class}, key));
        }

        @Override
        public void set(String value) {
            Class<?>[] types = {String.class, boolean.class};
            call("set", types, key, Boolean.valueOf(value));
        }
    }

    /**
     * A setting that OneConfig keeps, either for Stream Hider, which rereads them twice a second, or
     * for itself.
     */
    private record OneConfigOption(String mod, String name) implements Setting {

        private static Object call(String mod, String method) {
            String settings =
                    mod.equals(STREAM_HIDER)
                            ? "dev.deftu.streamhider.config.StreamHiderConfig"
                            : "org.polyfrost.oneconfig.internal.OneConfigConfig";
            return Reflection.call(
                    mod,
                    () -> {
                        Object instance = Class.forName(settings).getField("INSTANCE").get(null);
                        return instance.getClass().getMethod(method).invoke(instance);
                    });
        }

        static void save(String mod) {
            call(mod, "save");
        }

        /** Calls {@code method} on what OneConfig stores for this setting. */
        private Object callStored(String method, Class<?>[] types, Object... arguments) {
            Object tree = call(mod, "getTree");
            return Reflection.call(
                    mod,
                    () -> {
                        Method find = tree.getClass().getMethod("getProp", String.class);
                        return find.getReturnType()
                                .getMethod(method, types)
                                .invoke(find.invoke(tree, name), arguments);
                    });
        }

        /** Only Stream Hider's getters give a choice from a list by its name. */
        private Object get() {
            return mod.equals(STREAM_HIDER)
                    ? call(mod, accessor("get", name))
                    : callStored("get", new Class<?>[0]);
        }

        @Override
        public String value() {
            return String.valueOf(get());
        }

        /**
         * Sets what is stored, because Stream Hider's own setters do nothing for a choice from a
         * list. OneConfig stores such a choice as its position.
         */
        @Override
        public void set(String text) {
            Object value =
                    switch (get()) {
                        case Boolean old -> Boolean.valueOf(text);
                        case Enum<?> old -> Enum.valueOf(old.getDeclaringClass(), text).ordinal();
                        default -> text;
                    };
            callStored("setAs", new Class<?>[] {Object.class}, value);
        }
    }

    /** The key that switches Stream Hider on and off. It is set by Minecraft's name for a key. */
    private record StreamHiderKeybind() implements Setting {

        private static final String KEYS = "org.polyfrost.oneconfig.api.ui.v1.keybind.";

        private static Object get() {
            return OneConfigOption.call(STREAM_HIDER, "getToggleKey");
        }

        @Override
        public String value() {
            return String.valueOf(get());
        }

        @Override
        public void set(String name) {
            InputConstants.Key wanted = InputConstants.getKey(name);
            int[] codes =
                    wanted.equals(InputConstants.UNKNOWN) ? null : new int[] {wanted.getValue()};
            Object key = get();
            Reflection.call(
                    STREAM_HIDER,
                    () ->
                            Class.forName(KEYS + "KeybindManager")
                                    .getMethod(
                                            "rebindFromMinecraft",
                                            Class.forName(KEYS + "OneConfigKeybind"),
                                            int[].class)
                                    .invoke(null, key, codes));
            OneConfigOption.save(STREAM_HIDER);
        }
    }

    /**
     * A file of skin overrides, which rereads them twice a second. {@code path} starts at the game's
     * folder. The value is the whole file as Latin-1, which keeps every byte of a picture, or empty if
     * there is no file.
     */
    private record OverrideFile(String path) implements Setting {

        private Path file() {
            return FabricLoader.getInstance().getGameDir().resolve(path);
        }

        @Override
        public String value() {
            try {
                return userEdited() ? Files.readString(file(), StandardCharsets.ISO_8859_1) : "";
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        }

        @Override
        public boolean userEdited() {
            return Files.exists(file());
        }

        @Override
        public void set(String value) {
            if (value.isEmpty()) {
                reset();
                return;
            }
            try {
                Files.createDirectories(file().getParent());
                Files.writeString(file(), value, StandardCharsets.ISO_8859_1);
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        }

        @Override
        public void reset() {
            try {
                Files.deleteIfExists(file());
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        }
    }

    /** Whether your cape shows, from Minecraft's skin options. */
    private record CapeOption() implements Setting {

        @Override
        public String value() {
            return String.valueOf(McUtils.options().isModelPartEnabled(PlayerModelPart.CAPE));
        }

        @Override
        public void set(String value) {
            McUtils.options().setModelPart(PlayerModelPart.CAPE, Boolean.parseBoolean(value));
            McUtils.options().save();
        }
    }
}

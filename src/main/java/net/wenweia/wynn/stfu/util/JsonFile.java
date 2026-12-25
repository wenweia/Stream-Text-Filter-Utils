package net.wenweia.wynn.stfu.util;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.function.Supplier;

/**
 * One JSON file that holds one object. A missing file loads as the defaults. So does one that cannot
 * be read, after it is moved aside to {@code <name>.broken}.
 */
public final class JsonFile<T> {

    private static final Gson GSON =
            new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

    private final Path path;
    private final Class<T> type;
    private final Supplier<T> defaults;

    public JsonFile(Path path, Class<T> type, Supplier<T> defaults) {
        this.path = path;
        this.type = type;
        this.defaults = defaults;
    }

    public T load() {
        if (!Files.exists(path)) return defaults.get();
        try {
            T loaded = GSON.fromJson(Files.readString(path), type);
            if (loaded != null) return loaded;
        } catch (IOException | JsonParseException e) {
            LogOnce.warn("Could not read " + path.getFileName() + ", so it starts afresh", e);
        }
        try {
            Files.move(path, sibling(".broken"), StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            LogOnce.warn("Could not move the broken " + path.getFileName() + " aside", e);
        }
        return defaults.get();
    }

    /** Writes a sibling file and moves it into place, so a crash or a power cut leaves the old one whole. */
    public synchronized void save(T value) {
        Path written = sibling(".tmp");
        try {
            Files.createDirectories(path.getParent());
            Files.writeString(
                    written,
                    GSON.toJson(value),
                    StandardOpenOption.CREATE,
                    StandardOpenOption.TRUNCATE_EXISTING,
                    StandardOpenOption.WRITE,
                    StandardOpenOption.SYNC);
            try {
                Files.move(
                        written,
                        path,
                        StandardCopyOption.ATOMIC_MOVE,
                        StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(written, path, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException e) {
            LogOnce.warn("Could not save " + path.getFileName(), e);
        }
    }

    private Path sibling(String suffix) {
        return path.resolveSibling(path.getFileName() + suffix);
    }
}

package com.haidan.carpetdan;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;

import java.io.Writer;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Stores {@code /botmemo} memos in a per-save file under the world data directory. The legacy
 * global config file is only read by an explicit migration command and is never overwritten.
 */
public final class BotMemoStore {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path LEGACY_FILE = FabricLoader.getInstance().getConfigDir()
            .resolve("carpet-dan-addition")
            .resolve("botmemo.json");
    private static final Type FILE_TYPE = new TypeToken<Map<String, SavedMemo>>() {
    }.getType();

    public enum LoadStatus {
        MISSING,
        LOADED,
        FAILED
    }

    public record LoadResult(LoadStatus status, Map<String, BotMemo> memos) {
    }

    private BotMemoStore() {
    }

    /**
     * A failed read is reported separately from a missing or legitimately empty file, so the
     * caller can preserve a corrupt but recoverable file instead of overwriting it at shutdown.
     */
    public static Path legacyFile() {
        return LEGACY_FILE;
    }

    public static LoadResult load(Path file) {
        if (!Files.exists(file)) {
            return new LoadResult(LoadStatus.MISSING, new HashMap<>());
        }
        if (!Files.isRegularFile(file)) {
            CarpetDanAddition.LOGGER.warn("botmemo: {} is not a regular file; leaving it untouched", file);
            return new LoadResult(LoadStatus.FAILED, new HashMap<>());
        }
        try {
            String raw = Files.readString(file, StandardCharsets.UTF_8);
            if (raw.trim().isEmpty()) {
                return new LoadResult(LoadStatus.LOADED, new HashMap<>());
            }
            Map<String, SavedMemo> saved = GSON.fromJson(raw, FILE_TYPE);
            if (saved == null) {
                CarpetDanAddition.LOGGER.warn("botmemo: {} does not contain a memo object; leaving it untouched", file);
                return new LoadResult(LoadStatus.FAILED, new HashMap<>());
            }
            Map<String, BotMemo> result = new HashMap<>();
            for (Map.Entry<String, SavedMemo> entry : saved.entrySet()) {
                if (entry.getKey() == null || entry.getKey().isBlank()) {
                    CarpetDanAddition.LOGGER.warn("botmemo: skipping memo with an empty name");
                    continue;
                }
                BotMemo memo = toMemo(entry.getValue());
                if (memo != null) {
                    result.put(entry.getKey(), memo);
                } else {
                    CarpetDanAddition.LOGGER.warn("botmemo: skipping invalid memo '{}'", entry.getKey());
                }
            }
            return new LoadResult(LoadStatus.LOADED, result);
        } catch (Exception e) {
            CarpetDanAddition.LOGGER.warn("botmemo: failed to read {}; leaving it untouched", file, e);
            return new LoadResult(LoadStatus.FAILED, new HashMap<>());
        }
    }

    /** Writes through a same-directory temporary file and preserves the old file on failure. */
    public static boolean save(Path file, Map<String, BotMemo> memos) {
        Path temp = null;
        try {
            Files.createDirectories(file.getParent());
            Map<String, SavedMemo> saved = new HashMap<>();
            for (Map.Entry<String, BotMemo> entry : memos.entrySet()) {
                if (!entry.getValue().isValid()) {
                    CarpetDanAddition.LOGGER.warn("botmemo: refusing to write invalid memo '{}'", entry.getKey());
                    return false;
                }
                saved.put(entry.getKey(), toSaved(entry.getValue()));
            }
            temp = Files.createTempFile(file.getParent(), "botmemo-", ".json.tmp");
            try (Writer writer = Files.newBufferedWriter(temp, StandardCharsets.UTF_8)) {
                GSON.toJson(saved, FILE_TYPE, writer);
                writer.flush();
            }
            try {
                Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING);
            }
            temp = null;
            return true;
        } catch (Exception e) {
            CarpetDanAddition.LOGGER.warn("botmemo: failed to write {}", file, e);
            return false;
        } finally {
            if (temp != null) {
                try {
                    Files.deleteIfExists(temp);
                } catch (Exception ignored) {
                    // Best effort cleanup of the temporary file; the original file is untouched.
                }
            }
        }
    }

    private static SavedMemo toSaved(BotMemo memo) {
        SavedMemo saved = new SavedMemo();
        saved.dimension = memo.dimension().identifier().toString();
        saved.x = memo.x();
        saved.y = memo.y();
        saved.z = memo.z();
        saved.yaw = memo.yaw();
        saved.pitch = memo.pitch();
        saved.gameType = memo.gameType().getName();
        saved.sneaking = memo.actions().sneaking();
        saved.sprinting = memo.actions().sprinting();
        saved.forward = memo.actions().forward();
        saved.strafing = memo.actions().strafing();
        saved.actions = new ArrayList<>();
        for (BotMemo.ActionEntry entry : memo.actions().actions()) {
            SavedAction action = new SavedAction();
            action.type = entry.type();
            action.limit = entry.limit();
            action.interval = entry.interval();
            action.offset = entry.offset();
            action.isContinuous = entry.isContinuous();
            saved.actions.add(action);
        }
        return saved;
    }

    private static BotMemo toMemo(SavedMemo saved) {
        if (saved == null || saved.dimension == null || saved.dimension.isBlank()
                || !Double.isFinite(saved.x) || !Double.isFinite(saved.y) || !Double.isFinite(saved.z)
                || !Float.isFinite(saved.yaw) || !Float.isFinite(saved.pitch)
                || !Float.isFinite(saved.forward) || !Float.isFinite(saved.strafing)
                || saved.gameType == null) {
            return null;
        }
        try {
            Identifier identifier = Identifier.parse(saved.dimension);
            ResourceKey<Level> dimension = ResourceKey.create(Registries.DIMENSION, identifier);
            GameType gameType = GameType.byName(saved.gameType, null);
            if (gameType == null) {
                return null;
            }
            List<BotMemo.ActionEntry> actions = new ArrayList<>();
            if (saved.actions != null) {
                for (SavedAction action : saved.actions) {
                    if (action == null || action.type == null || action.type.isBlank()) {
                        return null;
                    }
                    // Older memo files did not store the continuous flag: infer it from the
                    // Carpet factory defaults (continuous() == limit -1, interval 1, offset 0).
                    boolean isContinuous = action.isContinuous != null
                            ? action.isContinuous
                            : action.limit == -1 && action.interval == 1 && action.offset == 0;
                    BotMemo.ActionEntry entry = new BotMemo.ActionEntry(
                            action.type, action.limit, action.interval, action.offset, isContinuous);
                    if (!BotMemo.ActionData.isValidEntry(entry)) {
                        return null;
                    }
                    actions.add(entry);
                }
            }
            BotMemo.ActionData data = new BotMemo.ActionData(
                    saved.sneaking, saved.sprinting, saved.forward, saved.strafing, List.copyOf(actions));
            BotMemo memo = new BotMemo(dimension, saved.x, saved.y, saved.z, saved.yaw, saved.pitch, gameType, data);
            return memo.isValid() ? memo : null;
        } catch (Exception e) {
            CarpetDanAddition.LOGGER.warn("botmemo: skipping invalid memo for dimension {}", saved.dimension, e);
            return null;
        }
    }

    private static final class SavedMemo {
        String dimension;
        double x;
        double y;
        double z;
        float yaw;
        float pitch;
        String gameType;
        boolean sneaking;
        boolean sprinting;
        float forward;
        float strafing;
        List<SavedAction> actions;
    }

    private static final class SavedAction {
        String type;
        int limit;
        int interval;
        int offset;
        Boolean isContinuous;
    }
}

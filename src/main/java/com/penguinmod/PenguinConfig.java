package com.penguinmod;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import net.fabricmc.loader.api.FabricLoader;

/**
 * Mod settings, stored in config/penguinmod.json (created on first start; restart the game or
 * server after editing it).
 */
public final class PenguinConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    /** Tamed penguins with a sword in their mouth attack hostile mobs. Set to false to turn it off. */
    public static boolean penguinsAttackWithSword = true;

    private static class Data {
        boolean penguinsAttackWithSword = true;
    }

    private PenguinConfig() {}

    public static void load() {
        Path file = FabricLoader.getInstance().getConfigDir().resolve("penguinmod.json");
        Data data = new Data();
        if (Files.exists(file)) {
            try (Reader reader = Files.newBufferedReader(file)) {
                Data read = GSON.fromJson(reader, Data.class);
                if (read != null) {
                    data = read;
                }
            } catch (Exception e) {
                PenguinMod.LOGGER.warn("Could not read {}, using defaults", file, e);
            }
        }
        penguinsAttackWithSword = data.penguinsAttackWithSword;
        // (re)write the file so new settings always show up in it
        try (Writer writer = Files.newBufferedWriter(file)) {
            GSON.toJson(data, writer);
        } catch (IOException e) {
            PenguinMod.LOGGER.warn("Could not write {}", file, e);
        }
    }
}

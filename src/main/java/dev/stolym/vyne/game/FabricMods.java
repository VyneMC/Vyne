/*
 * This file is part of Stolym Studios project, licensed under the GPL-3.0 License.
 * Full license text is available in the LICENSE file in the project root.
 */

package dev.stolym.vyne.game;

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;
import dev.stolym.vyne.engine.detector.VyneVirtualMetadata;
import dev.stolym.vyne.util.VyneLogger;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import net.fabricmc.loader.api.entrypoint.EntrypointContainer;
import net.fabricmc.loader.api.metadata.ModMetadata;
import net.fabricmc.loader.api.metadata.Person;
import net.minecraft.class_437;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

public final class FabricMods {
    private static final Set<String> BUILT_IN = Set.of("minecraft", "java", "fabricloader", "mixinextras");

    private static Map<String, ConfigScreenFactory<?>> factories;

    private FabricMods() {}

    public static List<ModContainer> loaded() {
        List<ModContainer> mods = new ArrayList<>();
        for (ModContainer mod : FabricLoader.getInstance().getAllMods()) {
            ModMetadata meta = mod.getMetadata();
            if (mod.getContainingMod().isPresent()) continue;
            if (BUILT_IN.contains(meta.getId()) || "builtin".equals(meta.getType())) continue;
            if (meta instanceof VyneVirtualMetadata) continue;
            mods.add(mod);
        }
        return mods;
    }

    public static List<Map<String, String>> describe() {
        List<Map<String, String>> rows = new ArrayList<>();
        for (ModContainer mod : loaded()) {
            ModMetadata meta = mod.getMetadata();
            Map<String, String> row = new LinkedHashMap<>();
            row.put("id", meta.getId());
            row.put("name", meta.getName() == null || meta.getName().isBlank() ? meta.getId() : meta.getName());
            row.put("version", meta.getVersion().getFriendlyString());
            row.put("description", meta.getDescription() == null ? "" : meta.getDescription());
            row.put("authors", people(meta.getAuthors()));
            row.put("contributors", people(meta.getContributors()));
            row.put("license", String.join(", ", meta.getLicense()));
            row.put("homepage", meta.getContact().get("homepage").orElse(""));
            row.put("sources", meta.getContact().get("sources").orElse(""));
            row.put("issues", meta.getContact().get("issues").orElse(""));
            rows.add(row);
        }
        return rows;
    }

    private static String people(java.util.Collection<Person> people) {
        return people.stream().map(Person::getName).collect(Collectors.joining(", "));
    }

    public static byte[] icon(String modId) {
        try {
            Optional<ModContainer> mod = FabricLoader.getInstance().getModContainer(modId);
            if (mod.isEmpty()) return null;
            Optional<String> icon = mod.get().getMetadata().getIconPath(128);
            if (icon.isEmpty()) return null;
            Optional<Path> path = mod.get().findPath(icon.get());
            if (path.isEmpty() || !Files.isRegularFile(path.get())) return null;
            try (InputStream in = Files.newInputStream(path.get())) {
                return in.readAllBytes();
            }
        } catch (Throwable t) {
            VyneLogger.debug("[ModList] Could not read the icon of " + modId + ": " + t);
            return null;
        }
    }

    public static Object configScreen(String modId, Object parent) {
        ConfigScreenFactory<?> factory = factories().get(modId);
        return factory == null ? null : factory.create((class_437) parent);
    }

    public static boolean hasConfig(String modId, Object parent) {
        try {
            return configScreen(modId, parent) != null;
        } catch (Throwable t) {
            return false;
        }
    }

    private static synchronized Map<String, ConfigScreenFactory<?>> factories() {
        if (factories != null) return factories;
        Map<String, ConfigScreenFactory<?>> own = new HashMap<>();
        Map<String, ConfigScreenFactory<?>> provided = new HashMap<>();
        try {
            for (EntrypointContainer<ModMenuApi> container
                    : FabricLoader.getInstance().getEntrypointContainers("modmenu", ModMenuApi.class)) {
                String id = container.getProvider().getMetadata().getId();
                try {
                    ModMenuApi api = container.getEntrypoint();
                    ConfigScreenFactory<?> factory = api.getModConfigScreenFactory();
                    if (factory != null) own.put(id, factory);
                    Map<String, ConfigScreenFactory<?>> others = api.getProvidedConfigScreenFactories();
                    if (others != null) others.forEach(provided::putIfAbsent);
                } catch (Throwable t) {
                    VyneLogger.warn("[ModList] Mod Menu entrypoint of " + id + " failed: " + t);
                }
            }
        } catch (Throwable t) {
            VyneLogger.debug("[ModList] Mod Menu entrypoints unavailable: " + t);
        }
        provided.putAll(own);
        factories = provided;
        return provided;
    }
}

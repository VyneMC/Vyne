/*
 * This file is part of Stolym Studios project, licensed under the GPL-3.0 License.
 * Full license text is available in the LICENSE file in the project root.
 */

package dev.stolym.vyne.neoforge;

import java.net.URI;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.client.gui.screens.Screen;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.neoforgespi.language.IConfigurable;
import net.neoforged.neoforgespi.language.IModFileInfo;
import net.neoforged.neoforgespi.language.IModInfo;
import net.neoforged.neoforgespi.language.IModLanguageLoader;
import net.neoforged.neoforgespi.locating.ForgeFeature;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.apache.maven.artifact.versioning.ArtifactVersion;
import org.apache.maven.artifact.versioning.DefaultArtifactVersion;

public final class FabricModContainer extends ModContainer {
    private static final Logger LOGGER = LogManager.getLogger();
    private static final String BRIDGE = "dev.stolym.vyne.game.FabricMods";

    private final Map<String, String> data;
    private Boolean hasConfig;

    private FabricModContainer(Map<String, String> data) {
        super(new Info(data));
        this.data = data;
    }

    @SuppressWarnings("unchecked")
    public static List<ModContainer> all() {
        List<ModContainer> mods = new ArrayList<>();
        try {
            Object rows = Class.forName(BRIDGE).getMethod("describe").invoke(null);
            for (Map<String, String> row : (List<Map<String, String>>) rows) mods.add(new FabricModContainer(row));
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            LOGGER.debug("Fabric mods are not available to the mod list", e);
        }
        return mods;
    }

    public String get(String key) {
        return data.getOrDefault(key, "");
    }

    public byte[] icon() {
        try {
            return (byte[]) Class.forName(BRIDGE).getMethod("icon", String.class).invoke(null, getModId());
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            return null;
        }
    }

    public boolean hasConfig(Screen parent) {
        if (hasConfig == null) {
            try {
                hasConfig = (Boolean) Class.forName(BRIDGE).getMethod("hasConfig", String.class, Object.class).invoke(null, getModId(), parent);
            } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
                hasConfig = false;
            }
        }
        return hasConfig;
    }

    public Screen configScreen(Screen parent) throws ReflectiveOperationException {
        return (Screen) Class.forName(BRIDGE).getMethod("configScreen", String.class, Object.class).invoke(null, getModId(), parent);
    }

    @Override
    public IEventBus getEventBus() {
        return null;
    }

    private static final class Info implements IModInfo, IConfigurable {
        private final Map<String, String> data;
        private final ArtifactVersion version;

        Info(Map<String, String> data) {
            this.data = data;
            this.version = new DefaultArtifactVersion(data.getOrDefault("version", "0.0.0"));
        }

        @Override
        public IModFileInfo getOwningFile() {
            return null;
        }

        @Override
        public IModLanguageLoader getLoader() {
            return null;
        }

        @Override
        public String getModId() {
            return data.get("id");
        }

        @Override
        public String getDisplayName() {
            return data.getOrDefault("name", getModId());
        }

        @Override
        public String getDescription() {
            return data.getOrDefault("description", "");
        }

        @Override
        public ArtifactVersion getVersion() {
            return version;
        }

        @Override
        public List<? extends ModVersion> getDependencies() {
            return List.of();
        }

        @Override
        public List<? extends ForgeFeature.Bound> getForgeFeatures() {
            return List.of();
        }

        @Override
        public String getNamespace() {
            return getModId();
        }

        @Override
        public Map<String, Object> getModProperties() {
            return Map.of();
        }

        @Override
        public Optional<URL> getUpdateURL() {
            return Optional.empty();
        }

        @Override
        public Optional<URL> getModURL() {
            try {
                String homepage = data.getOrDefault("homepage", "");
                return homepage.isBlank() ? Optional.empty() : Optional.of(URI.create(homepage).toURL());
            } catch (Exception e) {
                return Optional.empty();
            }
        }

        @Override
        public Optional<String> getLogoFile() {
            return Optional.empty();
        }

        @Override
        public boolean getLogoBlur() {
            return false;
        }

        @Override
        public IConfigurable getConfig() {
            return this;
        }

        @Override
        public <T> Optional<T> getConfigElement(String... key) {
            return Optional.empty();
        }

        @Override
        public List<? extends IConfigurable> getConfigList(String... key) {
            return List.of();
        }
    }
}

package link.infra.indium;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Properties;

import org.slf4j.Logger;
import com.mojang.logging.LogUtils;

import link.infra.indium.renderer.aocalc.AoConfig;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.util.TriState;
import net.fabricmc.loader.api.FabricLoader;

public class Indium implements ClientModInitializer {
    public static final boolean ALWAYS_TESSELLATE_INDIUM;
    public static final AoConfig AMBIENT_OCCLUSION_MODE;
    public static final Logger LOGGER = LogUtils.getLogger();

    private static boolean asBoolean(String property, boolean defValue) {
        return switch (asTriState(property)) {
            case TRUE -> true;
            case FALSE -> false;
            default -> defValue;
        };
    }

    @SuppressWarnings({ "rawtypes", "unchecked" })
    private static <T extends Enum> T asEnum(String property, T defValue) {
        if (property == null || property.isEmpty()) {
            return defValue;
        }
        for (Enum obj : defValue.getClass().getEnumConstants()) {
            if (property.equalsIgnoreCase(obj.name())) {
                return (T) obj;
            }
        }
        return defValue;
    }

    private static TriState asTriState(String property) {
        if (property == null || property.isEmpty()) {
            return TriState.DEFAULT;
        }
        return switch (property.toLowerCase(Locale.ROOT)) {
            case "true" -> TriState.TRUE;
            case "false" -> TriState.FALSE;
            default -> TriState.DEFAULT;
        };
    }

    static {
        Path configFile = FabricLoader.getInstance().getConfigDir().resolve("indium-renderer.properties");
        Properties properties = new Properties();
        if (Files.exists(configFile)) {
            try (InputStream stream = Files.newInputStream(configFile)) {
                properties.load(stream);
            } catch (IOException e) {
                LOGGER.warn("[Indium] Could not read property file '{}'", configFile.toAbsolutePath(), e);
            }
        }
        ALWAYS_TESSELLATE_INDIUM = asBoolean((String) properties.computeIfAbsent("always-tesselate-blocks", a -> "auto"), false);
        AMBIENT_OCCLUSION_MODE = asEnum((String) properties.computeIfAbsent("ambient-occlusion-mode", a -> "auto"), AoConfig.ENHANCED);
        try (OutputStream stream = Files.newOutputStream(configFile)) {
            properties.store(stream, "Indium properties file");
        } catch (IOException e) {
            LOGGER.warn("[Indium] Could not store property file '{}'", configFile.toAbsolutePath(), e);
        }
    }

    @Override
    public void onInitializeClient() {
        LOGGER.info("[Indium] Delegating Fabric Rendering API (FRAPI) to Sodium 0.9.x native renderer ({})",
                FabricLoader.getInstance().isModLoaded("sodium") ? "active" : "pending");
    }
}

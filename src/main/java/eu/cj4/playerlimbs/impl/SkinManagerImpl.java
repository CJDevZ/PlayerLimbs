package eu.cj4.playerlimbs.impl;

import com.mojang.authlib.properties.Property;
import com.mojang.logging.LogUtils;
import eu.cj4.playerlimbs.api.SkinData;
import eu.cj4.playerlimbs.api.SkinManager;
import net.minecraft.server.Services;
import org.jspecify.annotations.NonNull;
import org.slf4j.Logger;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.net.URI;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

public class SkinManagerImpl implements SkinManager {
    private static final Logger LOGGER = LogUtils.getLogger();
    public static final SkinManagerImpl INSTANCE = new SkinManagerImpl();

    private final Map<String, CompletableFuture<Optional<SkinData>>> skinCache = new HashMap<>();
    private Services services;

    private SkinManagerImpl() {
    }

    void setServices(Services services) {
        this.services = services;
    }

    @Override
    public void addSkinData(@NonNull String hash, @NonNull SkinData skinData) {
        this.skinCache.put(hash, CompletableFuture.completedFuture(Optional.of(skinData)));
    }

    @Override
    public CompletableFuture<Optional<SkinData>> getOrLoad(@NonNull Property property) {
        if (this.services == null) {
            throw new RuntimeException("Accessed SkinManager too early!");
        }
        var profileTextures = this.services.sessionService().unpackTextures(property);
        var skin = profileTextures.skin();
        if (skin == null) return CompletableFuture.completedFuture(null);
        var url = skin.getUrl();
        var hash = skin.getHash();
        var slim = "slim".equals(skin.getMetadata("model"));
        return skinCache.computeIfAbsent(hash, _ -> CompletableFuture.supplyAsync(() -> {
            BufferedImage image = download(url);
            if (image == null) return Optional.empty();
            return Optional.of(new SkinData(image, slim));
        }));
    }

    private BufferedImage download(String url) {
        LOGGER.debug("Downloading HTTP texture from {}", url);

        try {
            var uri = URI.create(url).toURL();
            return ImageIO.read(uri);
        } catch (IOException e) {
            return null;
        }
    }
}

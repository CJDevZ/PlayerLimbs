package eu.cj4.playerlimbs.api;

import com.mojang.authlib.properties.Property;
import eu.cj4.playerlimbs.impl.SkinManagerImpl;
import org.jspecify.annotations.NonNull;

import java.util.Optional;
import java.util.concurrent.CompletableFuture;

public interface SkinManager {
    static SkinManager getInstance() {
        return SkinManagerImpl.INSTANCE;
    }

    void addSkinData(@NonNull String hash, @NonNull SkinData skinData);
    CompletableFuture<Optional<SkinData>> getOrLoad(@NonNull Property property);
}

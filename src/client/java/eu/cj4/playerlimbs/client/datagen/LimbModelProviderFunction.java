package eu.cj4.playerlimbs.client.datagen;

import net.minecraft.client.renderer.item.ClientItem;
import net.minecraft.data.CachedOutput;

import java.io.IOException;
import java.util.function.BiConsumer;

@FunctionalInterface
public interface LimbModelProviderFunction {
    void apply(
            LimbModelProvider provider,
            CachedOutput output,
            BiConsumer<String, ClientItem> addConsumer
    ) throws IOException;
}

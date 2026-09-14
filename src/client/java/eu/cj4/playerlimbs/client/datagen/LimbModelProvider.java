package eu.cj4.playerlimbs.client.datagen;

import com.google.common.hash.HashCode;
import com.google.gson.Gson;
import com.mojang.math.Transformation;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.minecraft.client.color.item.CustomModelDataSource;
import net.minecraft.client.data.models.model.ItemModelUtils;
import net.minecraft.client.renderer.item.ClientItem;
import net.minecraft.client.renderer.item.CompositeModel;
import net.minecraft.client.renderer.item.EmptyModel;
import net.minecraft.client.renderer.item.ItemModel;
import net.minecraft.client.renderer.item.properties.conditional.CustomModelDataProperty;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.Identifier;
import org.apache.commons.lang3.mutable.MutableInt;
import org.joml.Quaternionf;
import org.joml.Vector3d;
import org.joml.Vector3f;
import org.joml.Vector3i;
import org.jspecify.annotations.NonNull;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;
import java.util.stream.IntStream;

import static eu.cj4.playerlimbs.client.datagen.LimbGenerator.getSurface;

public class LimbModelProvider implements DataProvider {
    private final PackOutput.PathProvider modelPathProvider;
    private final PackOutput.PathProvider itemPathProvider;

    private final FabricPackOutput packOutput;
    private final LimbModelProviderFunction providerFunction;

    public LimbModelProvider(FabricPackOutput packOutput, LimbModelProviderFunction providerFunction) {
        this.packOutput = packOutput;
        this.modelPathProvider = packOutput.createPathProvider(PackOutput.Target.RESOURCE_PACK, "models");
        this.itemPathProvider = packOutput.createPathProvider(PackOutput.Target.RESOURCE_PACK, "items");
        this.providerFunction = providerFunction;
    }

    private void writeModel(CachedOutput cache, String asset, String raw) throws IOException {
        this.write(cache, modelPathProvider, asset, raw);
    }

    private <T> void writeModels(CachedOutput cache, String assetFormat, List<T> list, Function<T, String> toString) throws IOException {
        for (int i = 0; i < list.size(); i++) {
            this.write(cache, modelPathProvider, assetFormat.formatted(i), toString.apply(list.get(i)));
        }
    }

    private void write(CachedOutput cache, PackOutput.PathProvider pathProvider, String asset, String raw) throws IOException {
        var rawBytes = raw.getBytes(StandardCharsets.UTF_8);
        cache.writeIfNeeded(pathProvider.json(Identifier.fromNamespaceAndPath(packOutput.getModId(), asset)), rawBytes, HashCode.fromBytes(rawBytes));
    }

    public record LimbModel(String asset, ItemModel.Unbaked base, ItemModel.Unbaked layer, Vector3i scale) {
    }

    public LimbModel getLimbModel(CachedOutput cache, String path, int sx, int sy, int sz, float layerInflation) throws IOException {
        Gson GSON = new Gson();
        String pixelTexture = "playerlimbs:item/pixel";
        writeModel(cache, path, GSON.toJson(LimbGenerator.generateFullModel(sx, sy, sz, pixelTexture)));
        writeModels(cache, path + "/%s", LimbGenerator.generateFaceModels(sx, sy, sz, pixelTexture), GSON::toJson);
        var id = Identifier.fromNamespaceAndPath(packOutput.getModId(), path);
        var base = ItemModelUtils.tintedModel(id, IntStream.range(0, getSurface(sx, sy, sz)).mapToObj(i -> new CustomModelDataSource(i, 0)).toArray(CustomModelDataSource[]::new));
        var surface = getSurface(sx, sy, sz);
        var emptyModelUnbaked = new EmptyModel.Unbaked();

        MutableInt index = new MutableInt();
        var layer = new CompositeModel.Unbaked(LimbGenerator.eachExteriorFace(sx, sy, sz).map(q -> {
            var tintIndex = LimbGenerator.getTintIndex(q.dir(), q.x(), q.y(), q.z(), sx, sy, sz);
            return ItemModelUtils.conditional(new CustomModelDataProperty(tintIndex),
                    ItemModelUtils.tintedModel(id.withSuffix("/" + index.incrementAndGet()),
                            new CustomModelDataSource(tintIndex + surface, 0)), emptyModelUnbaked);
        }).toList(), Optional.of(new Transformation(new Vector3f(-layerInflation / 16.0f), null, new Vector3f((sx + layerInflation * 2) / sx, (sy + layerInflation * 2) / sy, (sz + layerInflation * 2) / sz), null)));
        return new LimbModel(path, base, layer, new Vector3i(sx, sy, sz));
    }

    public ClientItem getLimbItem(LimbModel model, Vector3d pivot, boolean flip180) {
        Vector3f translation = flip180 ? new Vector3f(
                (float) (0.5f + model.scale.x / 16.0 * pivot.x),
                (float) (0.5f - model.scale.y / 16.0 * pivot.y),
                (float) (0.5f + model.scale.z / 16.0 * pivot.z)
        ) : new Vector3f(
                (float) (0.5f - model.scale.x / 16.0 * pivot.x),
                (float) (0.5f - model.scale.y / 16.0 * pivot.y),
                (float) (0.5f - model.scale.z / 16.0 * pivot.z)
        );
        return new ClientItem(new CompositeModel.Unbaked(
                List.of(model.base, model.layer), Optional.of(
                        new Transformation(translation,
                                flip180 ? new Quaternionf(0f, 1f, 0f, 0f) : null, null, null)
                )), ClientItem.Properties.DEFAULT
        );
    }

    @Override
    public @NonNull CompletableFuture<?> run(@NonNull CachedOutput cache) {
        var contents = new HashMap<Identifier, ClientItem>();
        try {
            this.providerFunction.apply(this, cache, (itemPath, clientItem) ->
                    contents.put(Identifier.fromNamespaceAndPath(packOutput.getModId(), itemPath), clientItem));
        } catch (IOException e) {
            throw new RuntimeException(e);
        }

        return DataProvider.saveAll(cache, ClientItem.CODEC, itemPathProvider::json, contents);
    }

    @Override
    public @NonNull String getName() {
        return "LimbModelProvider";
    }
}

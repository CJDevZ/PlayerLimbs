package eu.cj4.playerlimbs.api;

import it.unimi.dsi.fastutil.booleans.BooleanImmutableList;
import it.unimi.dsi.fastutil.ints.IntImmutableList;
import net.minecraft.world.item.component.CustomModelData;
import org.jspecify.annotations.NonNull;

import java.awt.image.BufferedImage;
import java.util.Collections;

public record SkinData(@NonNull BufferedImage skinData, boolean slim) {
    public int[] getBoxData(int x, int y, int sx, int sy, int sz) {
        var array = new int[(sy * (sz + sx) + sx * sz) * 2];
        this.skinData.getRGB(x + sz, y, sx * 2, sz, array, 0, sx * 2);
        this.skinData.getRGB(x, y + sz, (sz + sx) * 2, sy, array, sx * sz * 2, (sz + sx) * 2);
        return array;
    }

    public CustomModelData getBoxDataLayered(int x, int y, int x1, int y1, int sx, int sy, int sz) {
        var layer0 = this.getBoxData(x, y, sx, sy, sz);
        var layer1 = this.getBoxData(x1, y1, sx, sy, sz);
        var layer1Opacity = new boolean[layer1.length];
        for (int i = 0; i < layer1.length; i++) {
            layer1Opacity[i] = (layer1[i] & 0xFF000000) != 0;
        }
        var colors = new int[layer0.length + layer1.length];
        System.arraycopy(layer0, 0, colors, 0, layer0.length);
        System.arraycopy(layer0, 0, colors, layer0.length, layer1.length);
        return new CustomModelData(Collections.emptyList(), new BooleanImmutableList(layer1Opacity), Collections.emptyList(), new IntImmutableList(colors));
    }
}

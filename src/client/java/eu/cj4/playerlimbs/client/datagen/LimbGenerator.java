package eu.cj4.playerlimbs.client.datagen;

import net.minecraft.core.Direction;

import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public final class LimbGenerator {
    private LimbGenerator() {
    }

    public record QuadFaces(int x, int y, int z, EnumSet<Direction> dirs) {
    }

    public record Quad(int x, int y, int z, Direction dir) {
    }

    public static Stream<Quad> eachExteriorFace(int sx, int sy, int sz) {
        var builder = Stream.<Quad>builder();
        for (int z = 0; z < sz; z++) for (int y = 0; y < sy; y++) for (int x = 0; x < sx; x++) {
            if (y == 0) builder.add(new Quad(x, y, z, Direction.DOWN));
            if (y == sy - 1) builder.add(new Quad(x, y, z, Direction.UP));
            if (z == sz - 1) builder.add(new Quad(x, y, z, Direction.SOUTH));
            if (x == 0) builder.add(new Quad(x, y, z, Direction.WEST));
            if (z == 0) builder.add(new Quad(x, y, z, Direction.NORTH));
            if (x == sx - 1) builder.add(new Quad(x, y, z, Direction.EAST));
        }
        return builder.build();
    }

    public static Stream<QuadFaces> eachExteriorCube(int sx, int sy, int sz) {
        var builder = Stream.<QuadFaces>builder();
        for (int z = 0; z < sz; z++) for (int y = 0; y < sy; y++) for (int x = 0; x < sx; x++) {
            if (x == 0 || y == 0 || z == 0 || x == sx - 1 || y == sy - 1 || z == sz - 1) {
                var faces = EnumSet.noneOf(Direction.class);
                if (x == 0) faces.add(Direction.WEST);
                if (x == sx - 1) faces.add(Direction.EAST);
                if (y == 0) faces.add(Direction.DOWN);
                if (y == sy - 1) faces.add(Direction.UP);
                if (z == 0) faces.add(Direction.NORTH);
                if (z == sz - 1) faces.add(Direction.SOUTH);
                builder.add(new QuadFaces(x, y, z, faces));
            }
        }
        return builder.build();
    }

    public static int getSurface(int x, int y, int z) {
        return 2 * ((x + z) * y + x * z);
    }

    public static Model generateFullModel(int sx, int sy, int sz, String pixelTexture) {
        var elements = new ArrayList<Element>(sx * sy * sz);
        eachExteriorCube(sx, sy, sz).forEach(q -> {
            var faces = q.dirs.stream().map(direction ->
                    Map.entry(direction.getSerializedName(), new Face(new int[]{0, 0, 1, 1}, getTintIndex(direction, q.x, q.y, q.z, sx, sy, sz))))
                    .collect(Collectors.toMap(
                            Map.Entry::getKey,
                            Map.Entry::getValue
                    ));
            elements.add(new Element(new int[]{q.x, q.y, q.z}, new int[]{q.x + 1, q.y + 1, q.z + 1}, faces));
        });
        return new Model(elements, Map.of("p", pixelTexture, "particle", "#p"));
    }

    public static List<Model> generateFaceModels(int sx, int sy, int sz, String pixelTexture) {
        var TEXTURE = Map.of("p", pixelTexture, "particle", "#p");
        var models = new ArrayList<Model>(getSurface(sx, sy, sz));
        eachExteriorFace(sx, sy, sz).forEach(q -> {
            models.add(new Model(Collections.singletonList(
                    new Element(new int[]{q.x, q.y, q.z}, new int[]{q.x + 1, q.y + 1, q.z + 1}, Map.of(q.dir.getSerializedName(), Face.UV_1x1))
            ), TEXTURE));
        });
        return models;
    }

    public static int getTintIndex(Direction dir, int x, int y, int z, int sx, int sy, int sz) {
        var horizontalLength = (sx + sz) * 2;
        var upDownSurface = sx * sz * 2;
        var upDownWidth = sx * 2;
        return switch (dir) {
            case Direction.DOWN -> sx + upDownWidth * z + (sx - x - 1);
            case Direction.UP -> upDownWidth * (sz - z - 1) + (sx - x - 1);
            case Direction.NORTH -> upDownSurface + sz + horizontalLength * (sy - y - 1) + (sx - x - 1);
            case Direction.SOUTH -> sx * sz * 2 + sz + sx + sz + horizontalLength * (sy - y - 1) + x;
            case Direction.WEST -> upDownSurface + sz + sx + horizontalLength * (sy - y - 1) + z;
            case Direction.EAST -> upDownSurface + horizontalLength * (sy - y - 1) + (sz - z - 1);
        };
    }

    public record Model(List<Element> elements, Map<String, String> textures) {
    }

    public record Element(int[] from, int[] to, Map<String, Face> faces) {
    }

    public record Face(int[] uv, String texture, int tintindex) {
        public static final Face UV_1x1 = new Face(new int[]{0, 0, 1, 1});

        public Face(int[] uv) {
            this(uv, 0);
        }

        public Face(int[] uv, int tintindex) {
            this(uv, "#p", tintindex);
        }
    }
}

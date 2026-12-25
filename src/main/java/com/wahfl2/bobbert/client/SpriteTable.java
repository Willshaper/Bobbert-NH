package com.wahfl2.bobbert.client;

import java.util.Collection;
import java.util.function.Function;

import org.embeddedt.embeddium.impl.util.collections.quadtree.Rect2i;

/** Tells which sprite is at a place in the texture atlas, for the squares that lie completely inside one sprite. */
public class SpriteTable {

    private static final int SHIFT = 3;
    private static final int SIZE = 1 << SHIFT;
    private static final char UNCLEAR = Character.MAX_VALUE;

    private final int width;
    private final int height;
    private final int columns;
    private final char[] squares;
    private final Object[] sprites;

    private SpriteTable(Rect2i atlas, int spriteCount) {
        width = atlas.width();
        height = atlas.height();
        columns = (width + SIZE - 1) >> SHIFT;
        squares = new char[columns * ((height + SIZE - 1) >> SHIFT)];
        sprites = new Object[spriteCount + 1];
    }

    /** Returns null if there are too many sprites. */
    public static <T> SpriteTable create(Rect2i atlas, Collection<T> sprites, Function<T, Rect2i> area) {
        if (sprites.size() >= UNCLEAR - 1) return null;
        SpriteTable table = new SpriteTable(atlas, sprites.size());
        int number = 0;
        for (T sprite : sprites) table.add(++number, sprite, area.apply(sprite));
        return table;
    }

    private void add(int number, Object sprite, Rect2i area) {
        sprites[number] = sprite;
        int right = Math.min(area.x() + area.width(), width);
        int bottom = Math.min(area.y() + area.height(), height);
        for (int y = area.y() >> SHIFT; y << SHIFT < bottom; y++) {
            for (int x = area.x() >> SHIFT; x << SHIFT < right; x++) {
                int square = y * columns + x;
                boolean inside = x << SHIFT >= area.x() && y << SHIFT >= area.y()
                    && (x + 1) << SHIFT <= right
                    && (y + 1) << SHIFT <= bottom;
                squares[square] = inside && squares[square] == 0 ? (char) number : UNCLEAR;
            }
        }
    }

    /** Returns null if the square isn't completely inside one sprite. */
    public Object find(int x, int y) {
        if (x < 0 || y < 0 || x >= width || y >= height) return null;
        char number = squares[(y >> SHIFT) * columns + (x >> SHIFT)];
        return number == UNCLEAR ? null : sprites[number];
    }
}

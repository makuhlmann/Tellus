package com.yucareux.tellus.world.realtime;

import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectMaps;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;

/**
 * Real-world temperatures at the points of a fixed grid, the points sitting at whole multiples of the spacing.
 * The server publishes a new field whenever a point changes; it never changes after that, so any thread may read it.
 */
public final class TemperatureField {
   public static final TemperatureField EMPTY = new TemperatureField(0, Long2ObjectMaps.emptyMap());
   private final int spacingBlocks;
   private final Long2ObjectMap<TemperatureField.Point> points;

   public TemperatureField(int spacingBlocks, Long2ObjectMap<TemperatureField.Point> points) {
      this.spacingBlocks = spacingBlocks;
      this.points = points == null || points.isEmpty()
         ? Long2ObjectMaps.emptyMap()
         : Long2ObjectMaps.unmodifiable(new Long2ObjectOpenHashMap<>(points));
   }

   public static long key(int gridX, int gridZ) {
      return (long)gridX << 32 | gridZ & 0xFFFFFFFFL;
   }

   public static int gridX(long key) {
      return (int)(key >> 32);
   }

   public static int gridZ(long key) {
      return (int)key;
   }

   public int spacingBlocks() {
      return this.spacingBlocks;
   }

   public boolean isEmpty() {
      return this.spacingBlocks <= 0 || this.points.isEmpty();
   }

   public int size() {
      return this.points.size();
   }

   public TemperatureField.Point point(int gridX, int gridZ) {
      return this.points.get(key(gridX, gridZ));
   }

   public float temperatureC(int blockX, int blockZ) {
      return this.sample(blockX, blockZ, false);
   }

   public float recentMeanTemperatureC(int blockX, int blockZ) {
      return this.sample(blockX, blockZ, true);
   }

   // Blends the four points around the block; without all four there is no temperature, and callers fall back to
   // the biome rather than to a lopsided guess.
   private float sample(int blockX, int blockZ, boolean recentMean) {
      if (this.isEmpty()) {
         return Float.NaN;
      }

      int spacing = this.spacingBlocks;
      int gridX = Math.floorDiv(blockX, spacing);
      int gridZ = Math.floorDiv(blockZ, spacing);
      float fx = (float)(blockX - (long)gridX * spacing) / spacing;
      float fz = (float)(blockZ - (long)gridZ * spacing) / spacing;
      float v00 = this.value(gridX, gridZ, recentMean);
      float v10 = this.value(gridX + 1, gridZ, recentMean);
      float v01 = this.value(gridX, gridZ + 1, recentMean);
      float v11 = this.value(gridX + 1, gridZ + 1, recentMean);
      if (!Float.isFinite(v00) || !Float.isFinite(v10) || !Float.isFinite(v01) || !Float.isFinite(v11)) {
         return Float.NaN;
      }

      float v0 = v00 + (v10 - v00) * fx;
      float v1 = v01 + (v11 - v01) * fx;
      return v0 + (v1 - v0) * fz;
   }

   private float value(int gridX, int gridZ, boolean recentMean) {
      TemperatureField.Point point = this.points.get(key(gridX, gridZ));
      if (point == null) {
         return Float.NaN;
      }

      return recentMean ? point.recentMeanTemperatureC() : point.temperatureC();
   }

   // recentMeanTemperatureC is the mean over the last three days, NaN when Open-Meteo had no history.
   public record Point(float temperatureC, float recentMeanTemperatureC, long updatedAtMs) {
   }
}

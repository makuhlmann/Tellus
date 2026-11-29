package com.yucareux.tellus.world.realtime;

import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import java.util.Arrays;
import net.minecraft.core.BlockPos;

final class TemperatureFieldTestSupport {
   private TemperatureFieldTestSupport() {
   }

   // One temperature at every grid point within two spacings of the block.
   static TemperatureField uniformField(float temperatureC, int spacingBlocks, BlockPos around) {
      Long2ObjectOpenHashMap<TemperatureField.Point> points = new Long2ObjectOpenHashMap<>();
      int centerX = Math.floorDiv(around.getX(), spacingBlocks);
      int centerZ = Math.floorDiv(around.getZ(), spacingBlocks);
      for (int dz = -2; dz <= 2; dz++) {
         for (int dx = -2; dx <= 2; dx++) {
            points.put(TemperatureField.key(centerX + dx, centerZ + dz), new TemperatureField.Point(temperatureC, temperatureC, System.currentTimeMillis()));
         }
      }

      return new TemperatureField(spacingBlocks, points);
   }

   // A client grid centred on the origin with one temperature.
   static TemperatureGrid uniformGrid(float temperatureC, int spacingBlocks) {
      float[] temperatures = new float[TemperatureGrid.GRID_POINTS];
      Arrays.fill(temperatures, temperatureC);
      return new TemperatureGrid(0, 0, spacingBlocks, temperatures, System.currentTimeMillis());
   }
}

package com.yucareux.tellus.world.realtime;

import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TemperatureFieldTest {
   private static final int SPACING = 1000;

   @Test
   void keysRoundTripNegativeCoordinates() {
      long key = TemperatureField.key(-3, 7);
      assertEquals(-3, TemperatureField.gridX(key));
      assertEquals(7, TemperatureField.gridZ(key));
      long other = TemperatureField.key(5, -2_000_000);
      assertEquals(5, TemperatureField.gridX(other));
      assertEquals(-2_000_000, TemperatureField.gridZ(other));
   }

   @Test
   void blendsTheFourPointsAroundTheBlock() {
      TemperatureField field = field(0, 0, 0.0F, 1, 0, 10.0F, 0, 1, 20.0F, 1, 1, 30.0F);
      assertEquals(0.0F, field.temperatureC(0, 0), 1.0E-4F);
      assertEquals(5.0F, field.temperatureC(500, 0), 1.0E-4F);
      assertEquals(10.0F, field.temperatureC(0, 500), 1.0E-4F);
      assertEquals(15.0F, field.temperatureC(500, 500), 1.0E-4F);
   }

   @Test
   void blendsAcrossNegativeCells() {
      TemperatureField field = field(-1, -1, -4.0F, 0, -1, 4.0F, -1, 0, -4.0F, 0, 0, 4.0F);
      assertEquals(0.0F, field.temperatureC(-500, -500), 1.0E-4F);
      assertEquals(-4.0F, field.temperatureC(-1000, -250), 1.0E-4F);
   }

   @Test
   void aMissingCornerLeavesTheCellWithoutATemperature() {
      TemperatureField field = field(0, 0, 0.0F, 1, 0, 10.0F, 0, 1, 20.0F);
      assertTrue(Float.isNaN(field.temperatureC(500, 500)));
      assertTrue(Float.isNaN(TemperatureField.EMPTY.temperatureC(0, 0)));
   }

   @Test
   void recentMeanBlendsSeparately() {
      Long2ObjectOpenHashMap<TemperatureField.Point> points = new Long2ObjectOpenHashMap<>();
      for (int z = 0; z <= 1; z++) {
         for (int x = 0; x <= 1; x++) {
            points.put(TemperatureField.key(x, z), new TemperatureField.Point(5.0F, -3.0F, 1L));
         }
      }

      TemperatureField field = new TemperatureField(SPACING, points);
      assertEquals(5.0F, field.temperatureC(400, 600), 1.0E-4F);
      assertEquals(-3.0F, field.recentMeanTemperatureC(400, 600), 1.0E-4F);
   }

   private static TemperatureField field(Object... values) {
      Long2ObjectOpenHashMap<TemperatureField.Point> points = new Long2ObjectOpenHashMap<>();
      for (int i = 0; i < values.length; i += 3) {
         float temperature = (Float)values[i + 2];
         points.put(TemperatureField.key((Integer)values[i], (Integer)values[i + 1]), new TemperatureField.Point(temperature, temperature, 1L));
      }

      return new TemperatureField(SPACING, points);
   }
}

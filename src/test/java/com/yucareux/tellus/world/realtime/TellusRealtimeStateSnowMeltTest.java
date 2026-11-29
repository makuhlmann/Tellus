package com.yucareux.tellus.world.realtime;

import java.util.Arrays;
import net.minecraft.core.BlockPos;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TellusRealtimeStateSnowMeltTest {
   private static final BlockPos POS = new BlockPos(100, 64, -100);
   private static final int SPACING_BLOCKS = 1024;

   @AfterEach
   void resetState() {
      TellusRealtimeState.reset();
   }

   @Test
   void warmAirMeltsSnowWithoutRealTimeWeather() {
      serverWeather(false, TellusRealtimeState.PrecipitationMode.CLEAR, false, SnowGrid.empty(), 6.0F);
      assertEquals(0.5F, TellusRealtimeState.snowMeltChance(POS));
   }

   @Test
   void coldAirKeepsSnow() {
      serverWeather(false, TellusRealtimeState.PrecipitationMode.CLEAR, false, SnowGrid.empty(), 1.0F);
      assertEquals(0.0F, TellusRealtimeState.snowMeltChance(POS));
   }

   @Test
   void realTimeSnowfallLaysSnowWhereItIsColdOrUnknown() {
      serverWeather(true, TellusRealtimeState.PrecipitationMode.SNOW, false, SnowGrid.empty(), 1.0F);
      assertTrue(TellusRealtimeState.shouldApplySnow(POS.getX(), POS.getZ()));
      assertTrue(TellusRealtimeState.shouldApplySnow(50_000, 50_000));
   }

   @Test
   void realTimeSnowfallElsewhereMeltsSnowWhereItIsWarm() {
      serverWeather(true, TellusRealtimeState.PrecipitationMode.SNOW, false, SnowGrid.empty(), 6.0F);
      assertFalse(TellusRealtimeState.shouldApplySnow(POS.getX(), POS.getZ()));
      assertEquals(0.5F, TellusRealtimeState.snowMeltChance(POS));
   }

   @Test
   void recentSnowCoverKeepsItsSnow() {
      float[] deepSnow = new float[SnowGrid.GRID_POINTS];
      Arrays.fill(deepSnow, 1.0F);
      SnowGrid snowGrid = new SnowGrid(0, 0, SPACING_BLOCKS, deepSnow);
      serverWeather(true, TellusRealtimeState.PrecipitationMode.RAIN, true, snowGrid, 6.0F);
      assertEquals(0.0F, TellusRealtimeState.snowMeltChance(POS));
   }

   @Test
   void realTimeRainMeltsSnowWhereNoneLies() {
      serverWeather(true, TellusRealtimeState.PrecipitationMode.RAIN, true, new SnowGrid(0, 0, SPACING_BLOCKS, null), 6.0F);
      assertEquals(0.5F, TellusRealtimeState.snowMeltChance(POS));
   }

   @Test
   void noTemperatureMeltsNoSnow() {
      assertEquals(0.0F, TellusRealtimeState.snowMeltChance(POS));
   }

   // Snow melting is the server's: a client on the same thread with its own grid must not change it.
   @Test
   void meltingReadsTheServerEvenOnTheClientThread() {
      serverWeather(false, TellusRealtimeState.PrecipitationMode.CLEAR, false, SnowGrid.empty(), 6.0F);
      TellusRealtimeState.updateWeatherState(
         false, TellusRealtimeState.PrecipitationMode.CLEAR, false, SnowGrid.empty(), TemperatureFieldTestSupport.uniformGrid(-10.0F, SPACING_BLOCKS)
      );
      assertEquals(0.5F, TellusRealtimeState.snowMeltChance(POS));
   }

   private static void serverWeather(
      boolean weatherEnabled, TellusRealtimeState.PrecipitationMode mode, boolean historicalSnow, SnowGrid snowGrid, float temperatureC
   ) {
      TellusRealtimeState.updateWeatherState(weatherEnabled, mode, historicalSnow, snowGrid);
      TellusRealtimeState.updateServerTemperatures(TemperatureFieldTestSupport.uniformField(temperatureC, SPACING_BLOCKS, POS));
   }
}

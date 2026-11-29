package com.yucareux.tellus.world.realtime;

import java.util.concurrent.atomic.AtomicReference;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.biome.Biome.Precipitation;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class TellusRealtimePrecipitationTest {
   private static final BlockPos POS = new BlockPos(100, 64, -100);
   private static final int SPACING_BLOCKS = 1024;

   @AfterEach
   void resetState() {
      TellusRealtimeState.reset();
   }

   @Test
   void localTemperaturePicksSnowOrRainWithoutRealTimeWeather() {
      serverTemperature(6.0F);
      assertEquals(Precipitation.RAIN, TellusRealtimeState.precipitationOverride(true, POS));
      serverTemperature(-5.0F);
      assertEquals(Precipitation.SNOW, TellusRealtimeState.precipitationOverride(true, POS));
      assertNull(TellusRealtimeState.precipitationOverride(false, POS));
   }

   @Test
   void theBiomeDecidesWhereNoTemperatureIsKnown() {
      serverTemperature(-5.0F);
      assertNull(TellusRealtimeState.precipitationOverride(true, new BlockPos(50_000, 64, 50_000)));
   }

   @Test
   void realTimeWeatherFallsAsTheLocalTemperatureSays() {
      TellusRealtimeState.updateWeatherState(true, TellusRealtimeState.PrecipitationMode.SNOW, false, SnowGrid.empty());
      serverTemperature(10.0F);
      assertEquals(Precipitation.RAIN, TellusRealtimeState.precipitationOverride(false, POS));
      assertEquals(Precipitation.SNOW, TellusRealtimeState.precipitationOverride(false, new BlockPos(50_000, 64, 50_000)));
   }

   // An integrated server: the client thread draws its own player's grid, the server keeps everyone's points.
   @Test
   void theClientThreadReadsItsOwnGrid() throws InterruptedException {
      serverTemperature(6.0F);
      AtomicReference<Precipitation> client = new AtomicReference<>();
      Thread clientThread = new Thread(() -> {
         TellusRealtimeState.updateWeatherState(
            false, TellusRealtimeState.PrecipitationMode.CLEAR, false, SnowGrid.empty(), TemperatureFieldTestSupport.uniformGrid(-10.0F, SPACING_BLOCKS)
         );
         client.set(TellusRealtimeState.precipitationOverride(true, POS));
      });
      clientThread.start();
      clientThread.join();
      assertEquals(Precipitation.SNOW, client.get());
      assertEquals(Precipitation.RAIN, TellusRealtimeState.precipitationOverride(true, POS));
   }

   private static void serverTemperature(float temperatureC) {
      TellusRealtimeState.updateServerTemperatures(TemperatureFieldTestSupport.uniformField(temperatureC, SPACING_BLOCKS, POS));
   }
}

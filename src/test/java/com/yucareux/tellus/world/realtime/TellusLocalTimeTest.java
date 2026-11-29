package com.yucareux.tellus.world.realtime;

import com.yucareux.tellus.worldgen.EarthProjection;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TellusLocalTimeTest {
   @AfterEach
   void deactivate() {
      TellusLocalTime.deactivate();
   }

   @Test
   void fifteenDegreesIsAnHour() {
      assertEquals(0L, TellusLocalTime.offsetTicksForLongitude(0.0));
      assertEquals(1000L, TellusLocalTime.offsetTicksForLongitude(15.0));
      assertEquals(-1000L, TellusLocalTime.offsetTicksForLongitude(-15.0));
      // Berlin is just under an hour ahead of 0 degrees, Tokyo a little over nine hours.
      assertEquals(894L, TellusLocalTime.offsetTicksForLongitude(13.405));
      assertEquals(9317L, TellusLocalTime.offsetTicksForLongitude(139.76));
   }

   @Test
   void theDateLineIsOneTimeOfDay() {
      assertEquals(-12000L, TellusLocalTime.offsetTicksForLongitude(180.0));
      assertEquals(-12000L, TellusLocalTime.offsetTicksForLongitude(-180.0));
      assertEquals(-11333L, TellusLocalTime.offsetTicksForLongitude(190.0));
      assertEquals(11333L, TellusLocalTime.offsetTicksForLongitude(-190.0));
      assertEquals(0L, TellusLocalTime.offsetTicksForLongitude(Double.NaN));
   }

   @Test
   void blocksMapToLongitudeAtTheWorldScale() {
      assertEquals(0L, TellusLocalTime.offsetTicksAt(100_000.0));
      TellusLocalTime.activate(null, 30.0);
      double fifteenDegreesEast = EarthProjection.longitudeToBlockX(15.0, 30.0);
      assertEquals(1000L, TellusLocalTime.offsetTicksAt(fifteenDegreesEast));
      assertEquals(-1000L, TellusLocalTime.offsetTicksAt(-fifteenDegreesEast));
   }

   @Test
   void localTimeNeverGoesBelowZero() {
      assertEquals(30_500L, TellusLocalTime.localTicks(30_000L, 500L));
      assertEquals(18_000L, TellusLocalTime.localTicks(6_000L, -12_000L));
      assertEquals(0L, TellusLocalTime.localTicks(12_000L, -12_000L));
   }

   @Test
   void theNightSkipLastsUntilTheLastSleeperWakes() {
      // Shared clock at 18:00 at 0 degrees (tick 12000): an hour east wakes after 11 hours, an hour west after 13.
      long reference = 24_000L * 5 + 12_000L;
      assertEquals(12_000L, TellusLocalTime.ticksUntilEveryLocal(reference, new long[]{0L}, 0));
      assertEquals(11_000L, TellusLocalTime.ticksUntilEveryLocal(reference, new long[]{1000L}, 0));
      assertEquals(13_000L, TellusLocalTime.ticksUntilEveryLocal(reference, new long[]{1000L, -1000L}, 0));
      assertEquals(0L, TellusLocalTime.ticksUntilEveryLocal(24_000L * 3, new long[]{0L}, 0));
   }

   @Test
   void samplingNests() {
      assertFalse(TellusLocalTime.isSampling());
      long outer = TellusLocalTime.beginSampling(500L);
      assertEquals(500L, TellusLocalTime.samplingOffset());
      long inner = TellusLocalTime.beginSampling(-200L);
      assertEquals(-200L, TellusLocalTime.samplingOffset());
      TellusLocalTime.endSampling(inner);
      assertEquals(500L, TellusLocalTime.samplingOffset());
      TellusLocalTime.endSampling(outer);
      assertFalse(TellusLocalTime.isSampling());
      assertEquals(0L, TellusLocalTime.samplingOffset());
   }

   @Test
   void theServerOptionIsSavedWithTheWorld(@TempDir Path world) throws IOException {
      Path file = world.resolve(TellusServerOptions.RELATIVE_PATH);
      assertFalse(TellusServerOptions.load(file).localTime());
      assertTrue(TellusServerOptions.load(file).setLocalTime(true));
      assertTrue(Files.isRegularFile(file));
      assertTrue(TellusServerOptions.load(file).localTime());
      assertTrue(TellusServerOptions.load(file).setLocalTime(false));
      assertFalse(TellusServerOptions.load(file).localTime());
   }
}

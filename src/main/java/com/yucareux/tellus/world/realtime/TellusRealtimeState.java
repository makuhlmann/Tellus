package com.yucareux.tellus.world.realtime;

import java.util.Objects;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biome.Precipitation;

/**
 * Real-time weather and temperature, shared by the server and the client. The flags and the snow grid are the
 * same for every player, so both sides may write them. Temperatures are not: the server knows every grid point
 * near a player, each client only the 3x3 around itself. On an integrated server both live in this one class, so
 * a read picks its side by thread: the thread that received the client's weather update reads the client's
 * grid, every other thread (server, world generation) the server's points.
 */
public final class TellusRealtimeState {
   private static final float SNOW_THRESHOLD = 0.35F;
   private static final float SNOW_JITTER = 0.15F;
   private static volatile boolean weatherEnabled;
   private static volatile boolean historicalSnowEnabled;
   private static volatile TellusRealtimeState.PrecipitationMode precipitationMode = TellusRealtimeState.PrecipitationMode.CLEAR;
   private static volatile SnowGrid snowGrid = SnowGrid.empty();
   private static volatile SnowGrid clientSnowGrid = SnowGrid.empty();
   private static volatile TemperatureGrid clientTemperatureGrid = TemperatureGrid.empty();
   private static volatile Thread clientThread;
   private static volatile TemperatureField serverTemperatures = TemperatureField.EMPTY;

   private TellusRealtimeState() {
   }

   // The server's side: the flags every player shares. Temperatures go through updateServerTemperatures.
   public static void updateWeatherState(
      boolean weatherEnabled, TellusRealtimeState.PrecipitationMode precipitationMode, boolean historicalSnowEnabled, SnowGrid snowGrid
   ) {
      TellusRealtimeState.weatherEnabled = weatherEnabled;
      TellusRealtimeState.historicalSnowEnabled = historicalSnowEnabled;
      TellusRealtimeState.precipitationMode = Objects.requireNonNull(precipitationMode, "precipitationMode");
      TellusRealtimeState.snowGrid = snowGrid == null ? SnowGrid.empty() : snowGrid;
   }

   // The client's side, called on the client thread with the update the server sent this player. The calling
   // thread becomes the one that reads the client's grid.
   public static void updateWeatherState(
      boolean weatherEnabled,
      TellusRealtimeState.PrecipitationMode precipitationMode,
      boolean historicalSnowEnabled,
      SnowGrid snowGrid,
      TemperatureGrid temperatureGrid
   ) {
      TellusRealtimeState.weatherEnabled = weatherEnabled;
      TellusRealtimeState.historicalSnowEnabled = historicalSnowEnabled;
      TellusRealtimeState.precipitationMode = Objects.requireNonNull(precipitationMode, "precipitationMode");
      TellusRealtimeState.clientSnowGrid = snowGrid == null ? SnowGrid.empty() : snowGrid;
      TellusRealtimeState.clientTemperatureGrid = temperatureGrid == null ? TemperatureGrid.empty() : temperatureGrid;
      TellusRealtimeState.clientThread = Thread.currentThread();
   }

   public static void updateServerTemperatures(TemperatureField temperatures) {
      TellusRealtimeState.serverTemperatures = temperatures == null ? TemperatureField.EMPTY : temperatures;
   }

   public static void clearRealtimeWeather() {
      TellusRealtimeState.weatherEnabled = false;
      TellusRealtimeState.historicalSnowEnabled = false;
      TellusRealtimeState.precipitationMode = TellusRealtimeState.PrecipitationMode.CLEAR;
      TellusRealtimeState.snowGrid = SnowGrid.empty();
   }

   // Everything, for a client leaving its server.
   public static void reset() {
      resetServer();
      TellusRealtimeState.clientSnowGrid = SnowGrid.empty();
      TellusRealtimeState.clientTemperatureGrid = TemperatureGrid.empty();
      TellusRealtimeState.clientThread = null;
   }

   // The server's half only, so an integrated server stopping its real-time state leaves its client's alone.
   public static void resetServer() {
      clearRealtimeWeather();
      TellusRealtimeState.serverTemperatures = TemperatureField.EMPTY;
   }

   public static boolean isWeatherEnabled() {
      return weatherEnabled;
   }

   public static boolean isHistoricalSnowEnabled() {
      return historicalSnowEnabled;
   }

   public static TellusRealtimeState.PrecipitationMode precipitationMode() {
      return precipitationMode;
   }

   public static SnowGrid snowGrid() {
      return Thread.currentThread() == clientThread ? clientSnowGrid : snowGrid;
   }

   public static TemperatureGrid clientTemperatureGrid() {
      return clientTemperatureGrid;
   }

   public static TemperatureField serverTemperatures() {
      return serverTemperatures;
   }

   // The temperature at the block for whichever side is asking: rain and snow drawn on the client, falling and
   // settling on the server.
   public static float realWorldTemperatureC(BlockPos pos) {
      return pos == null ? Float.NaN : temperatureAt(pos.getX(), pos.getZ());
   }

   private static float temperatureAt(int blockX, int blockZ) {
      return Thread.currentThread() == clientThread
         ? clientTemperatureGrid.sample(blockX, blockZ)
         : serverTemperatures.temperatureC(blockX, blockZ);
   }

   public static boolean hasRealWorldTemperature(BlockPos pos) {
      return WeatherTemperaturePolicy.hasTemperature(realWorldTemperatureC(pos));
   }

   // Lakes and lying snow only change on the server, so these always read the server's points.
   private static float serverTemperatureC(BlockPos pos) {
      return pos == null ? Float.NaN : serverTemperatures.temperatureC(pos.getX(), pos.getZ());
   }

   public static boolean canLakeFreeze(BlockPos pos) {
      return pos != null
         && WeatherTemperaturePolicy.canLakeFreeze(serverTemperatureC(pos), serverTemperatures.recentMeanTemperatureC(pos.getX(), pos.getZ()));
   }

   public static boolean canLakeIceMelt(BlockPos pos) {
      return pos != null
         && WeatherTemperaturePolicy.canLakeIceMelt(serverTemperatureC(pos), serverTemperatures.recentMeanTemperatureC(pos.getX(), pos.getZ()));
   }

   // Snow Tellus is laying itself stays: while real-time weather snows, and where recent snowfall says it still lies.
   public static float snowMeltChance(BlockPos pos) {
      if (pos == null || shouldApplySnow(pos.getX(), pos.getZ())) {
         return 0.0F;
      }

      return WeatherTemperaturePolicy.snowMeltChance(serverTemperatureC(pos));
   }

   // With real-time weather on, it rains or snows wherever Open-Meteo says it does near the players, even in a
   // biome without precipitation; which of the two follows the local temperature where Tellus knows it. Without
   // real-time weather, vanilla decides whether it rains and the local temperature only picks the kind.
   public static Precipitation precipitationOverride(boolean biomeHasPrecipitation, BlockPos pos) {
      float temperatureC = realWorldTemperatureC(pos);
      boolean hasTemperature = WeatherTemperaturePolicy.hasTemperature(temperatureC);
      TellusRealtimeState.PrecipitationMode mode = precipitationMode;
      if (weatherEnabled && mode != TellusRealtimeState.PrecipitationMode.CLEAR) {
         if (hasTemperature) {
            return WeatherTemperaturePolicy.shouldSnow(temperatureC) ? Precipitation.SNOW : Precipitation.RAIN;
         }

         return mode == TellusRealtimeState.PrecipitationMode.SNOW ? Precipitation.SNOW : Precipitation.RAIN;
      }

      if (!biomeHasPrecipitation || !hasTemperature) {
         return null;
      }

      return WeatherTemperaturePolicy.shouldSnow(temperatureC) ? Precipitation.SNOW : Precipitation.RAIN;
   }

   public static Precipitation precipitationOverride(Biome biome, BlockPos pos, int seaLevel) {
      Objects.requireNonNull(biome, "biome");
      return precipitationOverride(biome.hasPrecipitation(), Objects.requireNonNull(pos, "pos"));
   }

   // Before 26.x, Biome.shouldSnow asks for the temperature separately from getPrecipitationAt; it gets the same
   // answer: snow exactly where the precipitation override says snow, never where Tellus knows it is too warm.
   public static Boolean snowTemperatureOverride(boolean biomeHasPrecipitation, BlockPos pos) {
      Precipitation override = precipitationOverride(biomeHasPrecipitation, pos);
      if (override != null) {
         return override == Precipitation.SNOW;
      }

      return WeatherTemperaturePolicy.hasTemperature(realWorldTemperatureC(pos)) ? Boolean.FALSE : null;
   }

   public static float sampleSnowCoverage(int blockX, int blockZ) {
      if (!historicalSnowEnabled) {
         return 0.0F;
      } else {
         SnowGrid grid = snowGrid();
         if (grid != null && !grid.isEmpty()) {
            float base = grid.sample(blockX, blockZ);
            if (base <= 0.0F) {
               return 0.0F;
            } else {
               float jitter = (hashToUnit(blockX, blockZ) - 0.5F) * SNOW_JITTER;
               return Mth.clamp(base + jitter, 0.0F, 1.0F);
            }
         } else {
            return 0.0F;
         }
      }
   }

   // Real-time snowfall lays Tellus's snow cover wherever it snows: everywhere it reports snow, except where the
   // local temperature says the same weather falls as rain.
   public static boolean shouldApplySnow(int blockX, int blockZ) {
      if (weatherEnabled && precipitationMode == TellusRealtimeState.PrecipitationMode.SNOW) {
         float temperatureC = temperatureAt(blockX, blockZ);
         if (!WeatherTemperaturePolicy.hasTemperature(temperatureC) || WeatherTemperaturePolicy.shouldSnow(temperatureC)) {
            return true;
         }
      }

      return sampleSnowCoverage(blockX, blockZ) >= SNOW_THRESHOLD;
   }

   private static float hashToUnit(int x, int z) {
      long seed = x * 341873128712L + z * 132897987541L;
      seed ^= seed >>> 33;
      seed *= -49064778989728563L;
      seed ^= seed >>> 33;
      seed *= -4265267296055464877L;
      seed ^= seed >>> 33;
      return (float)(seed & 16777215L) / 1.6777215E7F;
   }

   public static enum PrecipitationMode {
      CLEAR,
      RAIN,
      SNOW,
      THUNDER;
   }
}

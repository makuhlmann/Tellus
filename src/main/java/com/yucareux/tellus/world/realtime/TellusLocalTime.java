package com.yucareux.tellus.world.realtime;

import com.yucareux.tellus.compat.MinecraftRelease;
import com.yucareux.tellus.worldgen.EarthProjection;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;

/**
 * Local time by longitude: Minecraft's own day keeps running for the whole server, and every place sees it shifted
 * by its longitude, the way sun time works on Earth. The server's clock is the time at 0 degrees; 15 degrees east
 * is an hour later. Each player is sent their own time, and on the server the checks that depend on the time of
 * day (beds, burning undead, dark enough to spawn, villagers, phantoms, daylight detectors) use the time where they
 * happen. Only versions with the hooks for all of that support it; see {@link #SUPPORTED}.
 */
public final class TellusLocalTime {
   public static final int TICKS_PER_DAY = 24000;
   // Minecraft 26.3 has the world clocks, attribute timelines and mixins this needs.
   public static final boolean SUPPORTED = "26.3".equals(MinecraftRelease.VERSION);
   // The regular time sync carries no clock, so a player is sent their time again once their offset moved this far
   // since the last update: a second of the day, about 1,100 blocks east or west at the default scale, or a teleport.
   static final long RESYNC_OFFSET_TICKS = 20L;
   private static final long NO_OFFSET = Long.MIN_VALUE;
   private static final ThreadLocal<long[]> SAMPLING_OFFSET = ThreadLocal.withInitial(() -> new long[]{NO_OFFSET});
   private static final ThreadLocal<Entity> TICKING_ENTITY = new ThreadLocal<>();
   private static final Map<UUID, Long> SENT_OFFSETS = new ConcurrentHashMap<>();
   private static volatile ServerLevel activeLevel;
   private static volatile double activeWorldScale;

   private TellusLocalTime() {
   }

   public static void activate(ServerLevel level, double worldScale) {
      activeWorldScale = worldScale;
      activeLevel = level;
   }

   public static void deactivate() {
      activeWorldScale = 0.0;
      activeLevel = null;
      SENT_OFFSETS.clear();
   }

   public static ServerLevel activeLevel() {
      return activeLevel;
   }

   public static boolean isActive(Object level) {
      ServerLevel active = activeLevel;
      return active != null && active == level;
   }

   // Sun time: 24000 ticks for 360 degrees, east later, wrapped so 180 degrees east and west are the same time.
   public static long offsetTicksForLongitude(double longitude) {
      if (!Double.isFinite(longitude)) {
         return 0L;
      }

      double wrapped = longitude - 360.0 * Math.floor((longitude + 180.0) / 360.0);
      return Math.round(wrapped / 360.0 * TICKS_PER_DAY);
   }

   public static long offsetTicksAt(double blockX) {
      double scale = activeWorldScale;
      return scale > 0.0 ? offsetTicksForLongitude(EarthProjection.blockXToLongitude(blockX, scale)) : 0L;
   }

   public static long offsetTicksFor(Entity entity) {
      return entity != null && isActive(entity.level()) ? offsetTicksAt(entity.getX()) : 0L;
   }

   // The shared clock seen at an offset, never below zero: the client's day count would go negative in a world's
   // first half day, and a whole day added keeps the time of day.
   public static long localTicks(long referenceTicks, long offsetTicks) {
      long local = referenceTicks + offsetTicks;
      return local < 0L ? Math.floorMod(local, TICKS_PER_DAY) : local;
   }

   // How far the shared clock has to move for the local time at every offset to reach tickOfDay: the night skip
   // runs until the last of the sleepers has their morning.
   public static long ticksUntilEveryLocal(long referenceTicks, long[] offsets, int tickOfDay) {
      long longest = 0L;
      for (long offset : offsets) {
         longest = Math.max(longest, Math.floorMod(tickOfDay - (referenceTicks + offset), (long)TICKS_PER_DAY));
      }

      return longest;
   }

   // While the server samples a time-driven attribute for one place, the timelines read the clock shifted by that
   // place's offset. Returns the previous offset for endSampling.
   public static long beginSampling(long offsetTicks) {
      long[] slot = SAMPLING_OFFSET.get();
      long previous = slot[0];
      slot[0] = offsetTicks;
      return previous;
   }

   public static void endSampling(long previous) {
      SAMPLING_OFFSET.get()[0] = previous;
   }

   public static boolean isSampling() {
      return SAMPLING_OFFSET.get()[0] != NO_OFFSET;
   }

   public static long samplingOffset() {
      long offset = SAMPLING_OFFSET.get()[0];
      return offset == NO_OFFSET ? 0L : offset;
   }

   // The entity the server thread is ticking, so "is it day?" asked during its tick means day where it stands.
   public static Entity beginEntity(Entity entity) {
      Entity previous = TICKING_ENTITY.get();
      TICKING_ENTITY.set(entity);
      return previous;
   }

   public static void endEntity(Entity previous) {
      TICKING_ENTITY.set(previous);
   }

   public static Entity tickingEntity() {
      return TICKING_ENTITY.get();
   }

   // Records the offset a player's time update carried; called as the update leaves for that player.
   public static void recordSentOffset(ServerPlayer player, long offsetTicks) {
      SENT_OFFSETS.put(player.getUUID(), offsetTicks);
   }

   // Sends a fresh time update to every player whose offset moved far since the last one, and forgets players who
   // left. Without it the sky would keep the offset of the last full update until the next one.
   public static void resyncMovedPlayers(MinecraftServer server) {
      if (activeLevel == null) {
         return;
      }

      for (ServerPlayer player : server.getPlayerList().getPlayers()) {
         Long sent = SENT_OFFSETS.get(player.getUUID());
         long offset = offsetTicksFor(player);
         if (sent == null || Math.abs(sent - offset) >= RESYNC_OFFSET_TICKS) {
            RealtimeVersionCompat.resyncTime(player);
         }
      }

      if (SENT_OFFSETS.size() > server.getPlayerList().getPlayerCount()) {
         SENT_OFFSETS.keySet().removeIf(id -> server.getPlayerList().getPlayer(id) == null);
      }
   }
}

package com.yucareux.tellus.world.realtime;

import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import java.lang.ref.WeakReference;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.network.protocol.game.ClientboundSetTimePacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.attribute.BedRule;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.clock.ClockNetworkState;
import net.minecraft.world.clock.WorldClock;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Minecraft 26.3 side of {@link TellusLocalTime}: the clock players are sent and the server's checks of the time. */
public final class LocalTimeWorld {
   // Vanilla's day timeline wakes sleepers at its "wake_up_from_sleep" marker, tick 0 of the day.
   private static final int WAKE_UP_TICK_OF_DAY = 0;
   private static final Long2IntOpenHashMap SKY_DARKEN_BY_OFFSET = new Long2IntOpenHashMap();
   private static long skyDarkenGameTime = Long.MIN_VALUE;
   // Weak, so a stopped integrated server is not kept alive by the cache.
   private static WeakReference<ServerLevel> skyDarkenLevel = new WeakReference<>(null);

   private LocalTimeWorld() {
   }

   // The time update a player gets: the Tellus Overworld's clock moved to their longitude. Players elsewhere, and
   // every other clock, get the shared time.
   public static ClientboundSetTimePacket forPlayer(ClientboundSetTimePacket packet, ServerPlayer player) {
      ServerLevel active = TellusLocalTime.activeLevel();
      long offset = active != null && player.level() == active ? TellusLocalTime.offsetTicksAt(player.getX()) : 0L;
      TellusLocalTime.recordSentOffset(player, offset);
      if (offset == 0L) {
         return packet;
      }

      Optional<Holder<WorldClock>> clock = active.dimensionTypeRegistration().value().defaultClock();
      if (clock.isEmpty()) {
         return packet;
      }

      Map<Holder<WorldClock>, ClockNetworkState> updates = new HashMap<>(packet.clockUpdates());
      boolean changed = false;
      for (Map.Entry<Holder<WorldClock>, ClockNetworkState> entry : updates.entrySet()) {
         if (sameClock(entry.getKey(), clock.get())) {
            ClockNetworkState state = entry.getValue();
            entry.setValue(new ClockNetworkState(TellusLocalTime.localTicks(state.totalTicks(), offset), state.partialTick(), state.rate()));
            changed = true;
         }
      }

      return changed ? new ClientboundSetTimePacket(packet.gameTime(), updates) : packet;
   }

   private static boolean sameClock(Holder<WorldClock> a, Holder<WorldClock> b) {
      if (a == b || a.equals(b)) {
         return true;
      }

      return a.unwrapKey().isPresent() && a.unwrapKey().equals(b.unwrapKey());
   }

   // How dark the sky is at x, the way Level.updateSkyBrightness works it out for the whole level, at local time.
   // Every offset is worked out once a tick on the server thread; sky light only changes over many ticks.
   public static int skyDarkenAt(ServerLevel level, double x, double y, double z) {
      long offset = TellusLocalTime.offsetTicksAt(x);
      MinecraftServer server = level.getServer();
      if (server == null || !server.isSameThread()) {
         return computeSkyDarken(level, x, y, z);
      }

      long gameTime = level.getGameTime();
      if (gameTime != skyDarkenGameTime || level != skyDarkenLevel.get()) {
         SKY_DARKEN_BY_OFFSET.clear();
         skyDarkenGameTime = gameTime;
         skyDarkenLevel = new WeakReference<>(level);
      }

      if (SKY_DARKEN_BY_OFFSET.containsKey(offset)) {
         return SKY_DARKEN_BY_OFFSET.get(offset);
      }

      int darken = computeSkyDarken(level, x, y, z);
      SKY_DARKEN_BY_OFFSET.put(offset, darken);
      return darken;
   }

   public static int skyDarkenAt(ServerLevel level, BlockPos pos) {
      return skyDarkenAt(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
   }

   private static int computeSkyDarken(ServerLevel level, double x, double y, double z) {
      // The attribute system samples SKY_LIGHT_LEVEL at the place's local time (LocalTimeAttributeSystemMixin).
      Float skyLight = level.environmentAttributes().getValue(EnvironmentAttributes.SKY_LIGHT_LEVEL, new Vec3(x, y, z));
      return (int)(15.0F - skyLight);
   }

   // Level.isBrightOutside at a place.
   public static boolean isBrightOutsideAt(ServerLevel level, double x, double y, double z) {
      return !level.dimensionType().hasFixedTime() && skyDarkenAt(level, x, y, z) < 4;
   }

   // Level.isDarkOutside at a place.
   public static boolean isDarkOutsideAt(ServerLevel level, BlockPos pos) {
      return !level.dimensionType().hasFixedTime() && skyDarkenAt(level, pos) >= 4;
   }

   // A bed that needs the dark asks for it at the bed.
   public static boolean canSleep(BedRule rule, Level level, BlockPos pos) {
      if (rule.canSleep() == BedRule.Rule.WHEN_DARK && level instanceof ServerLevel serverLevel && TellusLocalTime.isActive(serverLevel)) {
         return isDarkOutsideAt(serverLevel, pos);
      }

      return rule.canSleep(level);
   }

   // Players awake where it is day can't sleep, so they don't count towards the players needed to skip the night.
   public static boolean awakeInLocalDay(ServerPlayer player) {
      return !player.isSleeping()
         && player.level() instanceof ServerLevel level
         && TellusLocalTime.isActive(level)
         && isBrightOutsideAt(level, player.getX(), player.getEyeY(), player.getZ());
   }

   // The night skip moves the shared clock until the last of the sleepers has their morning; everyone else's time
   // jumps by as much, as in vanilla. Null when nobody in the level sleeps.
   public static Long ticksUntilSleepersWake(ServerLevel level, long totalTicks) {
      List<ServerPlayer> players = level.players();
      long[] offsets = players.stream().filter(ServerPlayer::isSleeping).mapToLong(player -> TellusLocalTime.offsetTicksAt(player.getX())).toArray();
      return offsets.length == 0 ? null : TellusLocalTime.ticksUntilEveryLocal(totalTicks, offsets, WAKE_UP_TICK_OF_DAY);
   }
}

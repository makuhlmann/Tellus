package com.yucareux.tellus.mixin;

import com.yucareux.tellus.world.realtime.LocalTimeWorld;
import com.yucareux.tellus.world.realtime.TellusLocalTime;
import java.util.function.BooleanSupplier;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.clock.ClockTimeMarker;
import net.minecraft.world.clock.ServerClockManager;
import net.minecraft.world.clock.WorldClock;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Which entity is ticking, for the time of day where it stands, and the night skip at local time. */
@Mixin(ServerLevel.class)
public abstract class LocalTimeServerLevelMixin {
   @Inject(method = "tick(Ljava/util/function/BooleanSupplier;)V", at = @At("HEAD"))
   private void tellus$forgetTickingEntity(BooleanSupplier haveTime, CallbackInfo ci) {
      // An entity whose tick threw never reached the end of it; nothing ticks between level ticks.
      TellusLocalTime.endEntity(null);
   }

   @Inject(method = "tickNonPassenger", at = @At("HEAD"))
   private void tellus$beginEntityTick(Entity entity, CallbackInfo ci) {
      TellusLocalTime.beginEntity(entity);
   }

   @Inject(method = "tickNonPassenger", at = @At("RETURN"))
   private void tellus$endEntityTick(Entity entity, CallbackInfo ci) {
      TellusLocalTime.endEntity(null);
   }

   @Inject(method = "tickPassenger", at = @At("HEAD"))
   private void tellus$beginPassengerTick(Entity vehicle, Entity passenger, CallbackInfo ci) {
      TellusLocalTime.beginEntity(passenger);
   }

   // A passenger ticks inside its vehicle's tick, so the vehicle is ticking again afterwards.
   @Inject(method = "tickPassenger", at = @At("RETURN"))
   private void tellus$endPassengerTick(Entity vehicle, Entity passenger, CallbackInfo ci) {
      TellusLocalTime.endEntity(vehicle);
   }

   // Vanilla moves the clock to the next wake-up marker, morning at the shared time; with local time the clock
   // moves until the last of the sleepers has their morning.
   @Redirect(
      method = "tick(Ljava/util/function/BooleanSupplier;)V",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/world/clock/ServerClockManager;moveToTimeMarker(Lnet/minecraft/core/Holder;Lnet/minecraft/resources/ResourceKey;)Lnet/minecraft/world/clock/ServerClockManager$MoveResult;"
      )
   )
   private ServerClockManager.MoveResult tellus$wakeAtLocalMorning(
      ServerClockManager clocks, Holder<WorldClock> clock, ResourceKey<ClockTimeMarker> marker
   ) {
      ServerLevel self = (ServerLevel)(Object)this;
      if (!TellusLocalTime.isActive(self)) {
         return clocks.moveToTimeMarker(clock, marker);
      }

      long totalTicks = clocks.getInstance(clock).totalTicks();
      Long ticks = LocalTimeWorld.ticksUntilSleepersWake(self, totalTicks);
      if (ticks == null) {
         return clocks.moveToTimeMarker(clock, marker);
      }

      if (ticks <= 0L) {
         return ServerClockManager.MoveResult.NOT_MOVED;
      }

      clocks.setTotalTicks(clock, totalTicks + ticks);
      return ServerClockManager.MoveResult.MOVED;
   }
}

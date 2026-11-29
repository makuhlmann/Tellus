package com.yucareux.tellus.mixin;

import com.yucareux.tellus.world.realtime.LocalTimeWorld;
import com.yucareux.tellus.world.realtime.TellusLocalTime;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.levelgen.PhantomSpawner;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Phantoms come for sleepless players where it is night, local time; vanilla checks the night once per level. */
@Mixin(PhantomSpawner.class)
public abstract class LocalTimePhantomSpawnerMixin {
   @Redirect(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerLevel;getSkyDarken()I"))
   private int tellus$checkEachPlayerInstead(ServerLevel level) {
      return TellusLocalTime.isActive(level) ? 15 : level.getSkyDarken();
   }

   @Redirect(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerPlayer;isSpectator()Z"))
   private boolean tellus$skipPlayersInDaylight(ServerPlayer player) {
      if (player.isSpectator()) {
         return true;
      }

      return player.level() instanceof ServerLevel level
         && TellusLocalTime.isActive(level)
         && LocalTimeWorld.skyDarkenAt(level, player.getX(), player.getEyeY(), player.getZ()) < 5;
   }
}

package com.yucareux.tellus.mixin;

import com.yucareux.tellus.world.realtime.LocalTimeWorld;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.SleepStatus;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Only players where it is night count towards the sleeping percentage: players in daytime can't sleep, and with
 * them counted a server with players around the world would never skip a night.
 */
@Mixin(SleepStatus.class)
public abstract class LocalTimeSleepStatusMixin {
   @Redirect(method = "update", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerPlayer;isSpectator()Z"))
   private boolean tellus$countOnlyLocalNight(ServerPlayer player) {
      return player.isSpectator() || LocalTimeWorld.awakeInLocalDay(player);
   }
}

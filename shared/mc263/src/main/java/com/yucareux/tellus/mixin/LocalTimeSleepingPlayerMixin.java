package com.yucareux.tellus.mixin;

import com.yucareux.tellus.world.realtime.LocalTimeWorld;
import net.minecraft.world.attribute.BedRule;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** A sleeper wakes when morning comes at their bed, local time, not when it comes at the shared clock. */
@Mixin(Player.class)
public abstract class LocalTimeSleepingPlayerMixin {
   @Redirect(
      method = "tick",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/world/attribute/BedRule;canSleep(Lnet/minecraft/world/level/Level;)Z")
   )
   private boolean tellus$stayAsleepAtLocalNight(BedRule rule, Level level) {
      Player self = (Player)(Object)this;
      return LocalTimeWorld.canSleep(rule, level, self.getSleepingPos().orElse(self.blockPosition()));
   }
}

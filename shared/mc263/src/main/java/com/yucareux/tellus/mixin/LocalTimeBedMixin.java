package com.yucareux.tellus.mixin;

import com.yucareux.tellus.world.realtime.LocalTimeWorld;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.attribute.BedRule;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.AbstractBedBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Going to bed needs night at the bed, local time, rather than at the shared clock. */
@Mixin(ServerPlayer.class)
public abstract class LocalTimeBedMixin {
   @Redirect(
      method = "startSleepInBed",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/world/attribute/BedRule;canSleep(Lnet/minecraft/world/level/Level;)Z")
   )
   private boolean tellus$canSleepAtLocalNight(
      BedRule rule, Level level, AbstractBedBlock block, BlockState state, BedRule bedRule, BlockPos pos
   ) {
      return LocalTimeWorld.canSleep(rule, level, pos);
   }
}

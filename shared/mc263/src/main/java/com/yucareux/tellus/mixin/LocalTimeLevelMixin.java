package com.yucareux.tellus.mixin;

import com.yucareux.tellus.world.realtime.LocalTimeWorld;
import com.yucareux.tellus.world.realtime.TellusLocalTime;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.LightLayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * The sky darkness the server checks, at local time: a level keeps one value for the whole level each tick. A
 * question about one block (dark enough for monsters to spawn, how bright for undead and daylight detectors) gets
 * the darkness there; "is it day?" asked while an entity ticks (undead seeking shade, foxes sleeping, drowned)
 * gets the answer where the entity is. Anything else keeps the shared time.
 */
@Mixin(Level.class)
public abstract class LocalTimeLevelMixin {
   // Overrides LevelReader's default, which uses the level-wide darkness.
   public int getMaxLocalRawBrightness(BlockPos pos) {
      LevelReader reader = (LevelReader)(Object)this;
      return reader.getMaxLocalRawBrightness(pos, this.tellus$skyDarkenAt(pos));
   }

   // Overrides LevelReader's default, which uses the level-wide darkness.
   public int getEffectiveSkyBrightness(BlockPos pos) {
      LevelReader reader = (LevelReader)(Object)this;
      return Math.max(0, reader.getBrightness(LightLayer.SKY, pos) - this.tellus$skyDarkenAt(pos));
   }

   @Unique
   private int tellus$skyDarkenAt(BlockPos pos) {
      Level self = (Level)(Object)this;
      return self instanceof ServerLevel level && TellusLocalTime.isActive(level) ? LocalTimeWorld.skyDarkenAt(level, pos) : self.getSkyDarken();
   }

   @Inject(method = "isBrightOutside", at = @At("HEAD"), cancellable = true)
   private void tellus$brightWhereTheEntityIs(CallbackInfoReturnable<Boolean> cir) {
      Entity entity = this.tellus$tickingEntity();
      if (entity != null) {
         cir.setReturnValue(LocalTimeWorld.isBrightOutsideAt((ServerLevel)(Object)this, entity.getX(), entity.getEyeY(), entity.getZ()));
      }
   }

   @Inject(method = "getSkyDarken", at = @At("HEAD"), cancellable = true)
   private void tellus$darkWhereTheEntityIs(CallbackInfoReturnable<Integer> cir) {
      Entity entity = this.tellus$tickingEntity();
      if (entity != null) {
         cir.setReturnValue(LocalTimeWorld.skyDarkenAt((ServerLevel)(Object)this, entity.getX(), entity.getEyeY(), entity.getZ()));
      }
   }

   @Unique
   private Entity tellus$tickingEntity() {
      if (!TellusLocalTime.isActive(this)) {
         return null;
      }

      Entity entity = TellusLocalTime.tickingEntity();
      return entity != null && entity.level() == (Object)this ? entity : null;
   }
}

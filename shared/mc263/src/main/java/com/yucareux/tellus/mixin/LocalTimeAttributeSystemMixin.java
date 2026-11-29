package com.yucareux.tellus.mixin;

import com.yucareux.tellus.world.realtime.LocalTimeValueSampler;
import com.yucareux.tellus.world.realtime.TellusLocalTime;
import java.util.Map;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.attribute.EnvironmentAttribute;
import net.minecraft.world.attribute.EnvironmentAttributeSystem;
import net.minecraft.world.attribute.SpatialAttributeInterpolator;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * On the server's Tellus Overworld, an attribute a timeline drives (undead burning, villager schedules, bees, cat
 * gifts, eyeblossoms, turtle eggs, the sun angle) is sampled at the local time of the place asked about instead of
 * the level-wide value of this tick. Clients already run their own clock at their local time.
 */
@Mixin(EnvironmentAttributeSystem.class)
public abstract class LocalTimeAttributeSystemMixin {
   @Shadow
   @Final
   private Map<EnvironmentAttribute<?>, ?> attributeSamplers;

   @Inject(
      method = "getValue(Lnet/minecraft/world/attribute/EnvironmentAttribute;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/attribute/SpatialAttributeInterpolator;)Ljava/lang/Object;",
      at = @At("HEAD"),
      cancellable = true
   )
   private void tellus$sampleAtLocalTime(
      EnvironmentAttribute<?> attribute, Vec3 pos, SpatialAttributeInterpolator interpolator, CallbackInfoReturnable<Object> cir
   ) {
      ServerLevel active = TellusLocalTime.activeLevel();
      if (active == null || pos == null || active.environmentAttributes() != (Object)this || TellusLocalTime.isSampling()) {
         return;
      }

      if (!(this.attributeSamplers.get(attribute) instanceof LocalTimeValueSampler sampler) || !sampler.tellus$isTimeBased()) {
         return;
      }

      long offset = TellusLocalTime.offsetTicksAt(pos.x);
      if (offset == 0L) {
         return;
      }

      long previous = TellusLocalTime.beginSampling(offset);
      try {
         cir.setReturnValue(sampler.tellus$computeAt(pos, interpolator));
      } finally {
         TellusLocalTime.endSampling(previous);
      }
   }
}

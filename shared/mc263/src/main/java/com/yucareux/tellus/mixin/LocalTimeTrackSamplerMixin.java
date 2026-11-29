package com.yucareux.tellus.mixin;

import com.yucareux.tellus.world.realtime.TellusLocalTime;
import net.minecraft.core.Holder;
import net.minecraft.util.KeyframeTrackSampler;
import net.minecraft.world.attribute.modifier.AttributeModifier;
import net.minecraft.world.clock.ClockManager;
import net.minecraft.world.clock.WorldClock;
import net.minecraft.world.timeline.AttributeTrackSampler;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * While local time samples an attribute for one place, a timeline reads its clock moved by that place's offset,
 * and leaves the value it cached for this tick to everyone else.
 */
@Mixin(AttributeTrackSampler.class)
public abstract class LocalTimeTrackSamplerMixin {
   @Shadow
   @Final
   private Holder<WorldClock> clock;
   @Shadow
   @Final
   private AttributeModifier<Object, Object> modifier;
   @Shadow
   @Final
   private KeyframeTrackSampler<Object> argumentSampler;
   @Shadow
   @Final
   private ClockManager clockManager;

   @Inject(method = "applyTimeBased", at = @At("HEAD"), cancellable = true)
   private void tellus$sampleAtLocalTime(Object value, int cacheTickId, CallbackInfoReturnable<Object> cir) {
      if (TellusLocalTime.activeLevel() != null && TellusLocalTime.isSampling()) {
         long ticks = TellusLocalTime.localTicks(this.clockManager.getInstance(this.clock).totalTicks(), TellusLocalTime.samplingOffset());
         cir.setReturnValue(this.modifier.apply(value, this.argumentSampler.sample(ticks)));
      }
   }
}

package com.yucareux.tellus.mixin;

import com.yucareux.tellus.world.realtime.LocalTimeValueSampler;
import java.util.List;
import net.minecraft.world.attribute.EnvironmentAttributeLayer;
import net.minecraft.world.attribute.SpatialAttributeInterpolator;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.timeline.AttributeTrackSampler;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

/** Lets local time sample one attribute at a place: see {@link LocalTimeAttributeSystemMixin}. */
@Mixin(targets = "net.minecraft.world.attribute.EnvironmentAttributeSystem$ValueSampler")
public abstract class LocalTimeValueSamplerMixin implements LocalTimeValueSampler {
   @Shadow
   @Final
   private List<EnvironmentAttributeLayer<?>> layers;
   @Unique
   private byte tellus$timeBased;

   @Shadow
   private Object computeValuePositional(Vec3 pos, SpatialAttributeInterpolator interpolator) {
      throw new AssertionError();
   }

   @Override
   public boolean tellus$isTimeBased() {
      if (this.tellus$timeBased == 0) {
         boolean timeline = false;
         for (EnvironmentAttributeLayer<?> layer : this.layers) {
            timeline |= layer instanceof AttributeTrackSampler<?, ?>;
         }

         this.tellus$timeBased = (byte)(timeline ? 1 : 2);
      }

      return this.tellus$timeBased == 1;
   }

   @Override
   public Object tellus$computeAt(Vec3 pos, SpatialAttributeInterpolator interpolator) {
      return this.computeValuePositional(pos, interpolator);
   }
}

package com.yucareux.tellus.world.realtime;

import net.minecraft.world.attribute.SpatialAttributeInterpolator;
import net.minecraft.world.phys.Vec3;

/** Added to the environment attribute system's value samplers so local time can sample them at a place. */
public interface LocalTimeValueSampler {
   // Whether a timeline drives the attribute, so its value depends on the time of day.
   boolean tellus$isTimeBased();

   // The value at the place, worked out afresh rather than from the level-wide value cached for this tick.
   Object tellus$computeAt(Vec3 pos, SpatialAttributeInterpolator interpolator);
}

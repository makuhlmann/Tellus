package com.yucareux.tellus.mixin;

import com.yucareux.tellus.world.realtime.LocalTimeWorld;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundSetTimePacket;
import net.minecraft.server.network.ServerCommonPacketListenerImpl;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * Gives each player their own local time. Every time update reaches a player through this one method, whoever
 * sends it (the regular sync, joining, respawning, /time, the night skip), and a broadcast hands the same packet
 * to everyone, so each player gets a copy with their clock moved.
 */
@Mixin(ServerCommonPacketListenerImpl.class)
public abstract class LocalTimePacketMixin {
   @ModifyVariable(
      method = "send(Lnet/minecraft/network/protocol/Packet;Lio/netty/channel/ChannelFutureListener;)V",
      at = @At("HEAD"),
      argsOnly = true,
      ordinal = 0
   )
   private Packet<?> tellus$sendLocalTime(Packet<?> packet) {
      if (packet instanceof ClientboundSetTimePacket time && (Object)this instanceof ServerGamePacketListenerImpl game && game.player != null) {
         return LocalTimeWorld.forPlayer(time, game.player);
      }

      return packet;
   }
}

package de.hugosmp.hub.mixin;

import de.hugosmp.hub.feature.SoundMod;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundEntityEventPacket;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Erkennt "Totem verbraucht" (Entity-Event 35) für die Custom Sounds. */
@Mixin(ClientPacketListener.class)
public class ClientPacketListenerMixin {
    @Inject(method = "handleEntityEvent(Lnet/minecraft/network/protocol/game/ClientboundEntityEventPacket;)V",
            at = @At("HEAD"), require = 0)
    private void thelionking$entityEvent(ClientboundEntityEventPacket packet, CallbackInfo ci) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || !mc.isSameThread() || packet.getEventId() != 35) return;
        Entity e = packet.getEntity(mc.level);
        if (e != null) SoundMod.onTotemPop(e);
    }
}

package de.hugosmp.hub.mixin;

import de.hugosmp.hub.HubJukebox;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.world.item.JukeboxSong;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "net.minecraft.client.renderer.LevelEventHandler")
public class LevelEventHandlerMixin {
    @Inject(method = "playJukeboxSong(Lnet/minecraft/core/Holder;Lnet/minecraft/core/BlockPos;)V", at = @At("HEAD"), cancellable = true, require = 0)
    private void thelionking$play(Holder<JukeboxSong> song, BlockPos pos, CallbackInfo ci) {
        if (HubJukebox.handle(song, pos)) ci.cancel();
    }
}

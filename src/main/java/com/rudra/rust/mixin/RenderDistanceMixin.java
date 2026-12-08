package com.rudra.rust.mixin;

import com.rudra.rust.RustCore;
import net.minecraft.client.MinecraftClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Adaptive render distance — evaluated once every 100 ticks (5 seconds)
 * so chunk loading does not thrash. The new distance is decided by Rust
 * ({@code RustCore.renderDistance}) from the current FPS.
 */
@Mixin(MinecraftClient.class)
public abstract class RenderDistanceMixin {
	private int rust$tickCounter = 0;

	@Inject(method = "tick", at = @At("RETURN"))
	private void tick(CallbackInfo ci) {
		MinecraftClient client = (MinecraftClient) (Object) this;
		if (client.world == null || client.player == null) {
			return;
		}
		if (++rust$tickCounter < 100) {
			return;
		}
		rust$tickCounter = 0;
		int current = client.options.getViewDistance().getValue();
		int suggested = RustCore.renderDistance(client.getCurrentFps(), current);
		if (suggested != current) {
			client.options.getViewDistance().setValue(suggested);
		}
	}
}

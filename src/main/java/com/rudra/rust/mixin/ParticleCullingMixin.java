package com.rudra.rust.mixin;

import com.rudra.rust.RustCore;
import net.minecraft.client.MinecraftClient;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Particle reduction — the decision is made by Rust
 * ({@code RustCore.shouldSpawn}), this mixin only asks it.
 *
 * <p>Targets {@link World#addParticle} because that is where the
 * 7-argument {@code addParticle} is actually declared; {@code ClientWorld}
 * inherits it. On the client the world is always a {@code ClientWorld},
 * so this only ever runs client-side in practice, and the mod itself is
 * client-only.</p>
 */
@Mixin(World.class)
public abstract class ParticleCullingMixin {

	@Inject(method = "addParticle", at = @At("HEAD"), cancellable = true)
	private void addParticle(ParticleEffect parameters, double x, double y, double z,
			double velocityX, double velocityY, double velocityZ, CallbackInfo ci) {
		MinecraftClient client = MinecraftClient.getInstance();
		if (client.player == null) {
			return;
		}
		if (!RustCore.shouldSpawn(client.player.squaredDistanceTo(x, y, z))) {
			ci.cancel();
		}
	}
}

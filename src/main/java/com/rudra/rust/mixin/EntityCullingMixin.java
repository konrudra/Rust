package com.rudra.rust.mixin;

import com.rudra.rust.RustCore;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.Frustum;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Entity culling — the decision is made by Rust
 * ({@code RustCore.shouldRender}), this mixin only asks it.
 */
@Mixin(EntityRenderer.class)
public abstract class EntityCullingMixin<T extends Entity> {

	@Inject(method = "shouldRender", at = @At("HEAD"), cancellable = true)
	private void shouldRender(T entity, Frustum frustum, double x, double y, double z,
			CallbackInfoReturnable<Boolean> cir) {
		MinecraftClient client = MinecraftClient.getInstance();
		if (client.player == null) {
			return;
		}
		if (!RustCore.shouldRender(entity.squaredDistanceTo(client.player), entity instanceof PlayerEntity)) {
			cir.setReturnValue(false);
		}
	}
}

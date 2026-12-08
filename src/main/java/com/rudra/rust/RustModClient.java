package com.rudra.rust;

import net.fabricmc.api.ClientModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Client entrypoint for the "Rust" mod.
 *
 * <p>Thin shim only: it forces {@link RustCore} to load the native Rust
 * library at startup and logs whether the Rust core or the Java fallback
 * is in use. All FPS decisions are made by Rust (see rust-core/).</p>
 */
public class RustModClient implements ClientModInitializer {
	public static final Logger LOGGER = LoggerFactory.getLogger("rust");

	@Override
	public void onInitializeClient() {
		if (RustCore.isAvailable()) {
			LOGGER.info("[Rust] Mod loaded — FPS decisions by native Rust core {}.", RustCore.version());
		} else {
			LOGGER.warn("[Rust] Mod loaded — native Rust core unavailable, Java fallback in use.");
		}
	}
}

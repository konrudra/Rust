package com.rudra.rust;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Locale;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Bridge to the native Rust core ({@code librust_core.so}).
 *
 * <p>This class is the ONLY place Java talks to Rust. It extracts the
 * bundled native library to a temp file and loads it with JNI. Every
 * FPS decision is then made by Rust; the Java fallbacks below are used
 * only if the native library cannot load at all, and they use the exact
 * same thresholds as the Rust code.</p>
 */
public final class RustCore {
	private static final Logger LOGGER = LoggerFactory.getLogger("rust");
	private static final boolean AVAILABLE;

	static {
		boolean ok = false;
		try {
			String os = System.getProperty("os.name").toLowerCase(Locale.ROOT);
			String arch = System.getProperty("os.arch").toLowerCase(Locale.ROOT);
			String resource = null;
			if (os.contains("linux") && arch.contains("64")) {
				resource = "/natives/linux-x86_64/librust_core.so";
			}
			if (resource != null) {
				try (InputStream in = RustCore.class.getResourceAsStream(resource)) {
					if (in != null) {
						Path tmp = Files.createTempFile("rust_core-", ".so");
						Files.copy(in, tmp, StandardCopyOption.REPLACE_EXISTING);
						tmp.toFile().deleteOnExit();
						System.load(tmp.toAbsolutePath().toString());
						ok = true;
						LOGGER.info("[Rust] Native Rust core {} loaded.", version());
					} else {
						LOGGER.warn("[Rust] Native library {} not found inside the JAR.", resource);
					}
				}
			} else {
				LOGGER.warn("[Rust] No native library bundled for this OS/arch ({} / {}).", os, arch);
			}
		} catch (Throwable t) {
			LOGGER.warn("[Rust] Native core failed to load, using Java fallback: {}", t.toString());
		}
		AVAILABLE = ok;
		if (!AVAILABLE) {
			LOGGER.warn("[Rust] Running on Java fallback decisions (same thresholds as Rust).");
		}
	}

	private RustCore() {
	}

	public static boolean isAvailable() {
		return AVAILABLE;
	}

	// --- Native methods (implemented in rust-core/src/lib.rs) ---
	public static native boolean shouldRenderEntity(double distSq, boolean isPlayer);

	public static native boolean shouldSpawnParticle(double distSq);

	public static native int suggestedRenderDistance(int fps, int current);

	public static native String version();

	// --- Dispatchers used by the mixins: Rust first, Java fallback only ---
	public static boolean shouldRender(double distSq, boolean isPlayer) {
		if (AVAILABLE) {
			return shouldRenderEntity(distSq, isPlayer);
		}
		return shouldRenderFallback(distSq, isPlayer);
	}

	public static boolean shouldSpawn(double distSq) {
		if (AVAILABLE) {
			return shouldSpawnParticle(distSq);
		}
		return shouldSpawnFallback(distSq);
	}

	public static int renderDistance(int fps, int current) {
		if (AVAILABLE) {
			return suggestedRenderDistance(fps, current);
		}
		return renderDistanceFallback(fps, current);
	}

	// --- Java fallbacks (identical thresholds to rust-core/src/lib.rs) ---
	static boolean shouldRenderFallback(double distSq, boolean isPlayer) {
		if (isPlayer || !Double.isFinite(distSq)) {
			return true;
		}
		return distSq <= 64.0 * 64.0;
	}

	static boolean shouldSpawnFallback(double distSq) {
		if (!Double.isFinite(distSq)) {
			return true;
		}
		return distSq <= 32.0 * 32.0;
	}

	static int renderDistanceFallback(int fps, int current) {
		if (fps <= 0) {
			return current;
		}
		if (fps < 30) {
			return Math.max(4, current - 1);
		}
		if (fps > 55) {
			return Math.min(16, current + 1);
		}
		return current;
	}
}

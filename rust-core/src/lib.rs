//! Rust FPS core for the "Rust" mod.
//!
//! All real FPS decisions live here, in Rust. The Java/Fabric side is a
//! thin shim: it only asks these functions what to do and does what they
//! say. Nothing in this file knows about Minecraft classes — it works on
//! plain numbers (distances, FPS), which is what makes it unit-testable.

use jni::objects::JClass;
use jni::sys::{jboolean, jdouble, jint, jstring};
use jni::JNIEnv;

/// Entities farther than this (blocks) from the player are not rendered.
pub const ENTITY_CULL_DISTANCE: f64 = 64.0;
/// Particles farther than this (blocks) from the player are not spawned.
pub const PARTICLE_CULL_DISTANCE: f64 = 32.0;
/// Lowest render distance the adaptive logic will ever pick.
pub const MIN_RENDER_DISTANCE: i32 = 4;
/// Highest render distance the adaptive logic will ever pick.
pub const MAX_RENDER_DISTANCE: i32 = 16;
/// Below this FPS the game is struggling: step the render distance down.
pub const LOW_FPS: i32 = 30;
/// Above this FPS there is headroom: step the render distance up.
pub const HIGH_FPS: i32 = 55;

/// Should this entity be rendered? Players are never culled.
/// `dist_sq` is the squared distance from the player, in blocks.
pub fn should_render_entity(dist_sq: f64, is_player: bool) -> bool {
    if is_player {
        return true;
    }
    if !dist_sq.is_finite() {
        return true; // Unknown distance: render, never hide something by mistake.
    }
    dist_sq <= ENTITY_CULL_DISTANCE * ENTITY_CULL_DISTANCE
}

/// Should this particle be spawned?
/// `dist_sq` is the squared distance from the player, in blocks.
pub fn should_spawn_particle(dist_sq: f64) -> bool {
    if !dist_sq.is_finite() {
        return true;
    }
    dist_sq <= PARTICLE_CULL_DISTANCE * PARTICLE_CULL_DISTANCE
}

/// Adaptive render distance: given the current FPS and render distance,
/// suggest the render distance to use. Steps by at most 1, so chunks do
/// not thrash. Returns `current` unchanged when FPS is healthy.
pub fn suggested_render_distance(fps: i32, current: i32) -> i32 {
    if fps <= 0 {
        return current;
    }
    if fps < LOW_FPS {
        (current - 1).max(MIN_RENDER_DISTANCE)
    } else if fps > HIGH_FPS {
        (current + 1).min(MAX_RENDER_DISTANCE)
    } else {
        current
    }
}

pub fn version() -> &'static str {
    env!("CARGO_PKG_VERSION")
}

// ---------------------------------------------------------------------------
// JNI bridge — the only place Java is mentioned. Each function is a thin
// wrapper around the pure logic above.
// ---------------------------------------------------------------------------

#[no_mangle]
pub extern "system" fn Java_com_rudra_rust_RustCore_shouldRenderEntity(
    _env: JNIEnv,
    _class: JClass,
    dist_sq: jdouble,
    is_player: jboolean,
) -> jboolean {
    should_render_entity(dist_sq, is_player != 0) as jboolean
}

#[no_mangle]
pub extern "system" fn Java_com_rudra_rust_RustCore_shouldSpawnParticle(
    _env: JNIEnv,
    _class: JClass,
    dist_sq: jdouble,
) -> jboolean {
    should_spawn_particle(dist_sq) as jboolean
}

#[no_mangle]
pub extern "system" fn Java_com_rudra_rust_RustCore_suggestedRenderDistance(
    _env: JNIEnv,
    _class: JClass,
    fps: jint,
    current: jint,
) -> jint {
    suggested_render_distance(fps, current)
}

#[no_mangle]
pub extern "system" fn Java_com_rudra_rust_RustCore_version(
    env: JNIEnv,
    _class: JClass,
) -> jstring {
    match env.new_string(version()) {
        Ok(s) => s.into_raw(),
        Err(_) => std::ptr::null_mut(),
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn entity_culling_keeps_close_entities_and_players() {
        assert!(should_render_entity(100.0, false)); // 10 blocks away
        assert!(should_render_entity(4096.0, false)); // exactly 64 blocks
        assert!(should_render_entity(1_000_000.0, true)); // far player: kept
        assert!(!should_render_entity(4097.0, false)); // just past 64 blocks
        assert!(should_render_entity(f64::NAN, false)); // unknown: render
    }

    #[test]
    fn particle_culling_keeps_close_particles() {
        assert!(should_spawn_particle(100.0));
        assert!(should_spawn_particle(1024.0)); // exactly 32 blocks
        assert!(!should_spawn_particle(1025.0));
    }

    #[test]
    fn render_distance_steps_down_when_slow() {
        assert_eq!(suggested_render_distance(20, 10), 9);
        assert_eq!(suggested_render_distance(20, 4), 4); // never below minimum
        assert_eq!(suggested_render_distance(0, 10), 10); // unknown FPS: unchanged
    }

    #[test]
    fn render_distance_steps_up_when_fast() {
        assert_eq!(suggested_render_distance(120, 10), 11);
        assert_eq!(suggested_render_distance(120, 16), 16); // never above maximum
        assert_eq!(suggested_render_distance(45, 10), 10); // healthy: unchanged
    }
}

# Rust

A lightweight FPS optimisation mod by Rudra. The name is **Rust** — and the
code really is Rust.

## What is Rust vs Java here? (honest split)

| Part | Language | What it does |
|---|---|---|
| `rust-core/src/lib.rs` | **Rust** | ALL FPS decisions: entity culling (>64 blocks, players never culled), particle reduction (>32 blocks), adaptive render distance (FPS < 30 → −1, FPS > 55 → +1, clamped 4–16). Pure functions, unit-tested with `cargo test`. |
| `src/main/java/com/rudra/rust/` | Java (thin shim) | Only loads the Rust library via JNI and asks it what to do. The three mixins call `RustCore` and follow its answer. If the native library ever fails to load, a Java fallback with the *same* thresholds is used and the log says so. |

No other authors' mods are bundled. The only Rust dependency is the `jni`
crate (0.21). The only Java dependencies are Fabric Loader + Yarn mappings.

## What it does in-game

1. **Entity culling** — entities more than 64 blocks away are not rendered.
2. **Particle reduction** — particles spawning more than 32 blocks away are dropped.
3. **Adaptive render distance** — checked every 5 seconds: low FPS steps the
   render distance down, high FPS steps it back up, at most 1 step at a time.

## Target

- Minecraft **1.21.1**, Fabric Loader 0.16.10, Java 21. Client-side only.
- Native library bundled: Linux x86_64 (`librust_core.so`, 260 KB, stripped).
  Windows/macOS are **not** bundled in this build — on those systems the mod
  loads but runs on the Java fallback (same thresholds).

## Build

```bash
./manual-build.sh
```

This runs `cargo test`, `cargo build --release`, copies the `.so` into the
JAR resources, compiles the Java shim with `javac` against the Yarn-named
1.21.1 client jar, and packages `rust-1.0.0.jar` (in this folder).
Full output is in `build.log`.

> Note: `./build.sh` (the Gradle/Loom build) does **not** work in this
> environment — the Gradle daemon cannot talk over loopback TCP here
> (Java loopback connections are blocked), so the manual build above is
> the working path. On a normal machine `./build.sh` should work.

## Install

1. Install Fabric Loader 0.16.10 for Minecraft 1.21.1 (Java 21).
2. Drop `rust-1.0.0.jar` into the `mods` folder.
3. Launch. The log should say: `[Rust] Native Rust core 1.0.0 loaded.`

## NOT yet tested

- **Not tested in-game on a real Minecraft client in this run.** The Rust
  logic is unit-tested (`cargo test`: 4/4 pass) and the JAR compiles and
  contains the mod metadata, mixins and native library, but no live game
  session was run here, so FPS gains are unmeasured and the mixins have not
  been exercised against a running 1.21.1 client yet.
- Not uploaded to Modrinth.

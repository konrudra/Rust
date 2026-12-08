#!/bin/bash
# Build the Rust mod end to end:
#  1. Rust core: cargo test + cargo build --release
#  2. Copy librust_core.so into the Fabric resources
#  3. Java/Fabric shim: Gradle (Fabric Loom) build with JDK 21
# Logs everything to build.log in this directory.
set -e
cd "$(dirname "$0")"
export PATH="$HOME/.cargo/bin:$PATH"
export JAVA_HOME="$HOME/workspace/tools/jdk-21.0.13.1+2"
export PATH="$JAVA_HOME/bin:$HOME/workspace/tools/gradle-8.9/bin:$PATH"
{
echo "=== Rust core: cargo test ==="
cargo test --release --manifest-path rust-core/Cargo.toml
echo "=== Rust core: cargo build --release ==="
cargo build --release --manifest-path rust-core/Cargo.toml
cp rust-core/target/release/librust_core.so src/main/resources/natives/linux-x86_64/librust_core.so
ls -lh src/main/resources/natives/linux-x86_64/librust_core.so
echo "=== Java/Fabric shim: gradle build ==="
gradle build --no-daemon
echo "=== Built JAR ==="
ls -lh build/libs/
} 2>&1 | tee build.log

#!/usr/bin/env bash
# Manual (no-Gradle) build for the Rust mod — used because the Gradle daemon
# cannot talk over loopback TCP in this environment (see README/build.log).
# Steps:
#   1. cargo test + cargo build --release (Rust core, librust_core.so)
#   2. javac the thin Java Fabric shim against the Yarn-named 1.21.1 client jar
#   3. package classes + fabric.mod.json + mixins config + hand-built refmap
#      + the Rust .so into rust-1.0.0.jar
# The Yarn-named client jar is prepared once in .manual/ (see .manual/README).
set -euo pipefail
cd "$(dirname "$0")"
LOG="build.log"
exec > >(tee -a "$LOG") 2>&1

echo "=== Rust mod manual build: $(date -u +%FT%TZ) ==="
export JAVA_HOME="$HOME/workspace/tools/jdk-21.0.13.1+2"
export PATH="$HOME/.cargo/bin:$JAVA_HOME/bin:$PATH"

echo "--- cargo test --release ---"
cargo test --release --manifest-path rust-core/Cargo.toml
echo "--- cargo build --release ---"
cargo build --release --manifest-path rust-core/Cargo.toml
mkdir -p src/main/resources/natives/linux-x86_64
cp rust-core/target/release/librust_core.so src/main/resources/natives/linux-x86_64/librust_core.so
ls -lh src/main/resources/natives/linux-x86_64/librust_core.so

echo "--- javac shim (against Yarn-named 1.21.1 client) ---"
rm -rf .manual/classes && mkdir -p .manual/classes
CP=".manual/client-named.jar:.manual/fabric-loader-0.16.10.jar:.manual/sponge-mixin.jar:.manual/slf4j-api.jar"
javac --release 21 -proc:none -cp "$CP" -d .manual/classes $(find src/main/java -name "*.java")

echo "--- package jar ---"
cp src/main/resources/fabric.mod.json src/main/resources/rust.mixins.json src/main/resources/rust.refmap.json .manual/classes/
mkdir -p .manual/classes/natives/linux-x86_64
cp src/main/resources/natives/linux-x86_64/librust_core.so .manual/classes/natives/linux-x86_64/
jar --create --file rust-1.0.0.jar -C .manual/classes .
ls -lh rust-1.0.0.jar
echo "--- jar contents ---"
unzip -l rust-1.0.0.jar
echo "=== manual build OK ==="

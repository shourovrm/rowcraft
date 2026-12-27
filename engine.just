# The Rust side: the engine library for Android and its Kotlin bindings.
ndk := env("ANDROID_NDK_HOME", env("ANDROID_HOME") / "ndk/28.2.13676358")

# Build the engine library for the given ABIs into the app (all release ABIs by default).
engine abis="arm64-v8a armeabi-v7a x86_64":
    ANDROID_NDK_HOME={{ndk}} cargo ndk $(printf -- '-t %s ' {{abis}}) --platform 29 \
        -o app/src/main/jniLibs build --release -p rowcraft-bridge --lib

# Regenerate the Kotlin bindings; run after changing a function or type the bridge exports.
bindings:
    cargo build -p rowcraft-bridge
    cargo run -q -p rowcraft-bindgen -- generate target/debug/librowcraft.so \
        --language kotlin --config bridge/uniffi.toml --out-dir app/src/main/uniffi --no-format

rust-check:
    cargo fmt --check
    cargo clippy -p rowcraft-bridge --all-targets -- -D warnings
    cargo test -p rowcraft-bridge

# Everything a release page needs, in dist/: one APK per ABI, a universal one, checksums.
release: engine build
    rm -rf dist && mkdir dist
    for apk in app/build/outputs/apk/release/app-*-release.apk; do \
        abi=$(basename "$apk" -release.apk); \
        cp "$apk" "dist/rowcraft-{{version}}-${abi#app-}.apk"; \
    done
    cd dist && sha256sum *.apk > SHA256SUMS

version := `sed -n 's/.*versionName = "\(.*\)"/\1/p' app/build.gradle.kts`

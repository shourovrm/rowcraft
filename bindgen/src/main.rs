//! Generates the app's Kotlin bindings from the built bridge library (`just bindings`).

fn main() {
    uniffi::uniffi_bindgen_main()
}

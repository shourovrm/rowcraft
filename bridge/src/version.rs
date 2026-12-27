/// The GridCraft release this library is built on.
#[uniffi::export]
pub fn engine_version() -> String {
    // The engine exports no version, so it is read from the version this crate asks for.
    include_str!("../Cargo.toml")
        .split_once("gridcraft-engine = { version = \"=")
        .and_then(|(_, rest)| rest.split_once('"'))
        .map(|(version, _)| version.to_string())
        .unwrap_or_default()
}

//! Which service endpoints this build talks to, fixed when it is built (`TGGCLIENT_CHANNEL`, checked by build.rs).
//!
//! - Production (the default): the production project and Store endpoints.
//! - Staging (`TGGCLIENT_CHANNEL=staging`): a private test build. It talks to staging project (`TGGCLIENT_SUPABASE_URL`)
//!   and Store (`TGGCLIENT_STORE_URL`) endpoints, both baked in, and installs beside the real app as "TGGClient Staging"
//!   (tauri.staging.conf.json, applied by scripts/release-build.mjs) with its own data folder and saved sign-ins, so
//!   it never touches the real app's data. build.rs refuses a staging build missing any staging address or given a
//!   production one, so it can't fall back to production.

/// A staging test build.
pub const STAGING: bool = match option_env!("TGGCLIENT_CHANNEL") {
    Some(channel) => same(channel, "staging"),
    None => false,
};

/// String equality a constant can use.
const fn same(a: &str, b: &str) -> bool {
    let (a, b) = (a.as_bytes(), b.as_bytes());
    if a.len() != b.len() {
        return false;
    }
    let mut i = 0;
    while i < a.len() {
        if a[i] != b[i] {
            return false;
        }
        i += 1;
    }
    true
}

/// The staging Store's origin (staging builds only; empty otherwise).
pub const STAGING_STORE: &str = match option_env!("TGGCLIENT_STORE_URL") {
    Some(url) if STAGING => url,
    _ => "",
};

/// The data folder's name (datadir.rs): the staging build keeps its own.
pub const DATA_FOLDER: &str = if STAGING { "TGGClient Staging" } else { "TGGClient" };

/// The system keychain's service for saved sign-ins: the staging build keeps its own.
pub const KEYRING_SERVICE: &str = if STAGING { "com.tggclient.desktop.staging" } else { "com.tggclient.desktop" };

/// Run-time overrides by environment variable (another Store, Supabase project, CurseForge proxy, Mojang endpoints, AI
/// gateway or its access key, attestation key, forced onboarding, the QA start page): development and measurement (`perf`)
/// builds only. A release build reads none of them, whatever is set; an isolated `TGGCLIENT_DATA_DIR` still gives it its own data
/// folder but unlocks nothing else. The addresses build.rs bakes in (`option_env!`) are unaffected.
pub const fn dev_overrides_allowed() -> bool {
    overrides_allowed(cfg!(debug_assertions), cfg!(feature = "perf"))
}

/// The overrides that also need an isolated data folder (`TGGCLIENT_DATA_DIR`) outside development builds: a measurement build
/// takes them only with isolated data; a release build never.
pub const fn isolated_overrides_allowed(isolated: bool) -> bool {
    isolated_allowed(cfg!(debug_assertions), cfg!(feature = "perf"), isolated)
}

const fn overrides_allowed(debug: bool, perf: bool) -> bool {
    debug || perf
}

const fn isolated_allowed(debug: bool, perf: bool, isolated: bool) -> bool {
    debug || (perf && isolated)
}

/// `TGGCLIENT_DATA_DIR` is set (an isolated data folder).
pub fn isolated() -> bool {
    std::env::var_os("TGGCLIENT_DATA_DIR").is_some()
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn release_builds_take_no_overrides() {
        assert!(!overrides_allowed(false, false));
        assert!(!isolated_allowed(false, false, true), "an isolated data folder unlocks nothing in a release build");
        assert!(!isolated_allowed(false, false, false));
    }

    #[test]
    fn development_and_measurement_builds_do() {
        assert!(overrides_allowed(true, false) && overrides_allowed(false, true));
        assert!(isolated_allowed(true, false, false));
        assert!(isolated_allowed(false, true, true) && !isolated_allowed(false, true, false));
        // This test binary is a development build.
        assert_eq!(dev_overrides_allowed(), cfg!(debug_assertions) || cfg!(feature = "perf"));
    }
}

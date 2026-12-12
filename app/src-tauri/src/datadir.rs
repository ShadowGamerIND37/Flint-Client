//! Where TGGClient keeps its profile, game and settings data.

use std::path::{Path, PathBuf};

/// The data folder's name ("TGGClient"; staging builds use their own: channel.rs).
pub const FOLDER: &str = crate::channel::DATA_FOLDER;

#[derive(Debug, PartialEq, Eq)]
pub struct DataDirs {
    pub data: PathBuf,
    pub local: PathBuf,
}

/// Use the current TGGClient data folder directly; no old-product folders are adopted.
pub fn settle() -> Option<DataDirs> {
    let root = dirs::data_dir()?.join(FOLDER);
    Some(DataDirs { data: root.clone(), local: root })
}

/// Whether a game is still using a profile folder. On other platforms, the caller's process scan handles it.
pub fn game_using(folder: &Path) -> Option<String> {
    #[cfg(windows)]
    { windows_processes_using(folder) }
    #[cfg(not(windows))]
    { let _ = folder; None }
}

#[cfg(windows)]
fn windows_processes_using(folder: &Path) -> Option<String> {
    use windows_sys::Wdk::System::Threading::{NtQueryInformationProcess, ProcessCommandLineInformation};
    use windows_sys::Win32::Foundation::{CloseHandle, INVALID_HANDLE_VALUE, UNICODE_STRING};
    use windows_sys::Win32::System::Diagnostics::ToolHelp::{CreateToolhelp32Snapshot, Process32FirstW, Process32NextW, PROCESSENTRY32W, TH32CS_SNAPPROCESS};
    use windows_sys::Win32::System::Threading::{OpenProcess, QueryFullProcessImageNameW, PROCESS_QUERY_LIMITED_INFORMATION};

    let needle = folder.display().to_string().to_lowercase();
    let own = std::process::id();
    // SAFETY: every handle is checked before use and closed; buffers are sized as the calls are told.
    unsafe {
        let snapshot = CreateToolhelp32Snapshot(TH32CS_SNAPPROCESS, 0);
        if snapshot == INVALID_HANDLE_VALUE {
            return Some("couldn't check what is running".into());
        }
        let mut entry: PROCESSENTRY32W = std::mem::zeroed();
        entry.dwSize = std::mem::size_of::<PROCESSENTRY32W>() as u32;
        let mut found = None;
        let mut more = Process32FirstW(snapshot, &mut entry) != 0;
        while more && found.is_none() {
            let pid = entry.th32ProcessID;
            let exe_len = entry.szExeFile.iter().position(|&c| c == 0).unwrap_or(entry.szExeFile.len());
            let exe = String::from_utf16_lossy(&entry.szExeFile[..exe_len]).to_lowercase();
            let process = if pid == own || pid == 0 { std::ptr::null_mut() } else { OpenProcess(PROCESS_QUERY_LIMITED_INFORMATION, 0, pid) };
            if !process.is_null() {
                let mut path = [0u16; 1024];
                let mut len = path.len() as u32;
                if QueryFullProcessImageNameW(process, 0, path.as_mut_ptr(), &mut len) != 0
                    && String::from_utf16_lossy(&path[..len as usize]).to_lowercase().starts_with(&needle)
                {
                    found = Some(format!("{exe} is running from it"));
                } else if exe == "java.exe" || exe == "javaw.exe" {
                    let mut needed = 0u32;
                    NtQueryInformationProcess(process, ProcessCommandLineInformation, std::ptr::null_mut(), 0, &mut needed);
                    if needed > 0 && needed < 1 << 20 {
                        // u64s: the UNICODE_STRING at its start is pointer-aligned.
                        let mut buffer = vec![0u64; (needed as usize).div_ceil(8)];
                        if NtQueryInformationProcess(process, ProcessCommandLineInformation, buffer.as_mut_ptr().cast(), needed, &mut needed) >= 0 {
                            let text = &*(buffer.as_ptr() as *const UNICODE_STRING);
                            if !text.Buffer.is_null() {
                                let line = std::slice::from_raw_parts(text.Buffer, text.Length as usize / 2);
                                if String::from_utf16_lossy(line).to_lowercase().contains(&needle) {
                                    found = Some("a game started from it is running".into());
                                }
                            }
                        }
                    }
                }
                CloseHandle(process);
            }
            more = Process32NextW(snapshot, &mut entry) != 0;
        }
        CloseHandle(snapshot);
        found
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn fresh_install_uses_the_tggclient_folder() {
        assert_eq!(FOLDER, "TGGClient");
        assert_eq!(FOLDER, crate::channel::DATA_FOLDER);
    }

    #[cfg(windows)]
    #[test]
    fn a_program_running_from_a_profile_folder_is_seen() {
        use crate::core::TestDir;
        let dir = TestDir::new();
        assert_eq!(windows_processes_using(&dir.0), None);
        let system = std::env::var("SystemRoot").unwrap_or_else(|_| r"C:\Windows".into());
        let ping = dir.0.join("ping.exe");
        std::fs::copy(Path::new(&system).join(r"System32\PING.EXE"), &ping).unwrap();
        let mut child = std::process::Command::new(&ping).args(["-n", "4", "127.0.0.1"]).stdout(std::process::Stdio::null()).spawn().unwrap();
        std::thread::sleep(std::time::Duration::from_millis(200));
        let seen = windows_processes_using(&dir.0);
        let _ = child.kill();
        let _ = child.wait();
        assert!(seen.is_some_and(|why| why.contains("running from it")));
    }
}

/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Rust head-to-head counterpart to bench/filesys/FilesysBench.vex.
 */

use std::fs;
use std::time::Instant;

fn main() {
    let path = "/tmp/vex_bench_fs_rust.bin";
    let chunk_size: usize = 262144;
    let mut payload = vec![0u8; chunk_size];
    for i in 0..chunk_size {
        payload[i] = ((i * 31 + 17) & 255) as u8;
    }

    let t0 = Instant::now();
    let mut total_bytes: u64 = 0;
    let mut write_ok = true;
    for _ in 0..64u32 {
        if fs::write(path, &payload).is_err() {
            write_ok = false;
            break;
        }
        let sz = match fs::metadata(path) {
            Ok(m) => m.len(),
            Err(_) => {
                write_ok = false;
                break;
            }
        };
        let read_back = match fs::read(path) {
            Ok(b) => b,
            Err(_) => {
                write_ok = false;
                break;
            }
        };
        total_bytes += sz + (read_back.len() as u64);
    }
    let _ = fs::remove_file(path);
    let elapsed_ns = t0.elapsed().as_nanos() as u64;

    println!("{}", elapsed_ns);
    println!("{}", total_bytes);
    if !write_ok || total_bytes != 33_554_432 {
        std::process::exit(1);
    }
}

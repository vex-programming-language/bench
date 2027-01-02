/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Rust head-to-head counterpart to bench/vex/filesys/MultiFileReadBench.vex.
 */

use std::fs;
use std::time::Instant;

fn fnv1a(data: &[u8]) -> u64 {
    let mut h: u64 = 14_695_981_039_346_656_037;
    for &b in data {
        h = (h ^ (b as u64)).wrapping_mul(1_099_511_628_211);
    }
    h
}

fn main() {
    let root = "/tmp/vex_bench_mfr_rust";
    let dirs = [
        "/tmp/vex_bench_mfr_rust/d0",
        "/tmp/vex_bench_mfr_rust/d1",
        "/tmp/vex_bench_mfr_rust/d2",
        "/tmp/vex_bench_mfr_rust/d3",
    ];
    let file_size: usize = 16384;
    let mut buf = vec![0u8; file_size];
    let mut ok = true;

    for (d, dir) in dirs.iter().enumerate() {
        if fs::create_dir_all(dir).is_err() {
            ok = false;
            break;
        }
        for f in 0..16usize {
            let seed = d * 37 + f * 13 + 7;
            for i in 0..file_size {
                buf[i] = (((i * 31 + seed) ^ (i >> 5)) & 255) as u8;
            }
            let fpath = format!("{}/f{:02}.bin", dir, f);
            if fs::write(&fpath, &buf).is_err() {
                ok = false;
                break;
            }
        }
        if !ok {
            break;
        }
    }

    let t0 = Instant::now();
    let mut total_files: u64 = 0;
    let mut total_bytes: u64 = 0;
    let mut xor_hash: u64 = 0;
    if ok {
        for round in 0..8u64 {
            let mut round_xor: u64 = 0;
            for dir in &dirs {
                if let Ok(entries) = fs::read_dir(dir) {
                    for entry in entries.flatten() {
                        if let Ok(content) = fs::read(entry.path()) {
                            total_bytes += content.len() as u64;
                            total_files += 1;
                            round_xor ^= fnv1a(&content);
                        }
                    }
                }
            }
            xor_hash = xor_hash.wrapping_add(round_xor).wrapping_add(round);
        }
    }
    let elapsed_ns = t0.elapsed().as_nanos() as u64;

    for dir in &dirs {
        for f in 0..16usize {
            let _ = fs::remove_file(format!("{}/f{:02}.bin", dir, f));
        }
        let _ = fs::remove_dir(dir);
    }
    let _ = fs::remove_dir(root);

    let check = xor_hash ^ total_bytes ^ total_files.wrapping_mul(1_315_423_911);
    println!("{}", elapsed_ns);
    println!("{}", check);
    if !ok || total_files != 512 || total_bytes != 8_388_608 {
        std::process::exit(1);
    }
}

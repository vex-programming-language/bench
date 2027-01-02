/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Rust head-to-head counterpart to bench/vex/filesys/RandomPreadBench.vex.
 */

use std::fs::{self, File};
use std::io::Write;
use std::os::unix::fs::FileExt;
use std::time::Instant;

fn sum_page(page: &[u8]) -> u64 {
    let mut s: u64 = 0;
    for (i, &b) in page.iter().enumerate() {
        s = s.wrapping_add((b as u64).wrapping_mul(((i & 63) + 1) as u64));
    }
    s
}

fn main() {
    let path = "/tmp/vex_bench_rpread_rust.bin";
    let page_size: usize = 4096;
    let total_pages: usize = 1024;
    let mut page = vec![0u8; page_size];

    let mut ok = true;
    match File::create(path) {
        Ok(mut wf) => {
            for p in 0..total_pages {
                for i in 0..page_size {
                    page[i] = (((i * 23 + p * 11 + 5) ^ (i >> 3)) & 255) as u8;
                }
                if wf.write_all(&page).is_err() {
                    ok = false;
                    break;
                }
            }
        }
        Err(_) => ok = false,
    }

    let t0 = Instant::now();
    let mut acc: u64 = 0;
    let mut total_bytes: u64 = 0;
    if ok {
        match File::open(path) {
            Ok(rf) => {
                let mut rng: u64 = 987_654_321;
                for _ in 0..4096u32 {
                    rng = rng
                        .wrapping_mul(6_364_136_223_846_793_005)
                        .wrapping_add(1_442_695_040_888_963_407);
                    let pg = (rng >> 32) & 1023;
                    let off = pg * 4096;
                    match rf.read_exact_at(&mut page, off) {
                        Ok(()) => {
                            total_bytes += page_size as u64;
                            acc = acc.wrapping_add(sum_page(&page));
                        }
                        Err(_) => {
                            ok = false;
                            break;
                        }
                    }
                }
            }
            Err(_) => ok = false,
        }
    }
    let elapsed_ns = t0.elapsed().as_nanos() as u64;

    let _ = fs::remove_file(path);

    let check = acc ^ total_bytes;
    println!("{}", elapsed_ns);
    println!("{}", check);
    if !ok || total_bytes != 16_777_216 {
        std::process::exit(1);
    }
}

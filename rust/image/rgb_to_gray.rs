/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Rust counterpart to bench/vex/image/RgbToGrayBench.vex (1M RGB24 -> gray).
 */

use std::time::Instant;

fn main() {
    let n: usize = 1_000_000;
    let mut rgb = vec![0u8; n * 3];
    let mut gray = vec![0u8; n];
    for i in 0..n {
        let p = i * 3;
        rgb[p] = ((i * 13 + 7) & 255) as u8;
        rgb[p + 1] = ((i * 29 + 41) & 255) as u8;
        rgb[p + 2] = ((i * 53 + 97) & 255) as u8;
    }

    let t0 = Instant::now();
    for i in 0..n {
        let p = i * 3;
        let r = rgb[p] as u32;
        let g = rgb[p + 1] as u32;
        let b = rgb[p + 2] as u32;
        gray[i] = ((77 * r + 150 * g + 29 * b) >> 8) as u8;
    }
    let elapsed_ns = t0.elapsed().as_nanos() as u64;

    let mut acc: u64 = 0;
    for i in 0..n {
        acc = acc.wrapping_add((gray[i] as u64) * ((i & 255) as u64 + 1));
    }

    println!("{}", elapsed_ns);
    println!("{}", acc);
}

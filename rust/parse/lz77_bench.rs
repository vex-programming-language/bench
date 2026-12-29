/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Rust counterpart to bench/vex/parse/Lz77Bench.vex (1M bytes LZ77 match finder).
 */

use std::time::Instant;

fn main() {
    let n: usize = 1_000_000;
    let mut buf = vec![0u8; n];
    let mut head = vec![0usize; 4096];

    for i in 0..n {
        let block = i / 64;
        let off = i & 63;
        buf[i] = (65 + ((off * 3 + (block & 7)) & 31)) as u8;
    }

    let t0 = Instant::now();
    let mut matches: u64 = 0;
    let mut matched_bytes: u64 = 0;
    let mut literals: u64 = 0;
    let mut i: usize = 0;
    while i + 3 < n {
        let h = (((buf[i] as u64) << 8) ^ ((buf[i + 1] as u64) << 4) ^ (buf[i + 2] as u64))
            .wrapping_mul(2654435761)
            >> 20;
        let slot = (h & 4095) as usize;
        let prev = head[slot];
        head[slot] = i;
        if prev > 0 && i > prev && (i - prev) <= 4095 {
            let mut m: usize = 0;
            while m < 18 && i + m < n && buf[prev + m] == buf[i + m] {
                m += 1;
            }
            if m >= 3 {
                matches += 1;
                matched_bytes += m as u64;
                i += m;
            } else {
                literals += 1;
                i += 1;
            }
        } else {
            literals += 1;
            i += 1;
        }
    }
    let elapsed_ns = t0.elapsed().as_nanos() as u64;

    let check = (matches.wrapping_mul(1_000_003)) ^ (matched_bytes.wrapping_mul(131)) ^ literals;
    println!("{}", elapsed_ns);
    println!("{}", check);
}

/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Rust counterpart to bench/vex/parse/RleCompressBench.vex (1M bytes RLE).
 */

use std::time::Instant;

fn main() {
    let n: usize = 1_000_000;
    let max_comp = n * 2;
    let mut src = vec![0u8; n];
    let mut comp = vec![0u8; max_comp];
    let mut dst = vec![0u8; n];

    let mut pos: usize = 0;
    let mut seed: u32 = 1;
    while pos < n {
        let run_len = ((seed % 12) + 1) as usize;
        let val = ((seed * 37) & 255) as u8;
        for _ in 0..run_len {
            if pos < n {
                src[pos] = val;
                pos += 1;
            }
        }
        seed += 1;
    }

    let t0 = Instant::now();
    let mut i: usize = 0;
    let mut c_len: usize = 0;
    while i < n {
        let val = src[i];
        let mut run: usize = 1;
        while i + run < n && run < 255 && src[i + run] == val {
            run += 1;
        }
        comp[c_len] = run as u8;
        comp[c_len + 1] = val;
        c_len += 2;
        i += run;
    }

    let mut d_pos: usize = 0;
    let mut c_pos: usize = 0;
    while c_pos + 1 < c_len {
        let run = comp[c_pos] as usize;
        let val = comp[c_pos + 1];
        for _ in 0..run {
            if d_pos < n {
                dst[d_pos] = val;
                d_pos += 1;
            }
        }
        c_pos += 2;
    }
    let elapsed_ns = t0.elapsed().as_nanos() as u64;

    let mut acc: u64 = (c_len as u64).wrapping_mul(1_000_003).wrapping_add(d_pos as u64);
    for &b in &dst {
        acc = acc.wrapping_add(b as u64);
    }

    println!("{}", elapsed_ns);
    println!("{}", acc);
}

/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Rust counterpart to bench/vex/parse/IntToStrBench.vex (1M u64 -> ASCII).
 */

use std::time::Instant;

fn main() {
    let mut tmp = [0u8; 24];

    let t0 = Instant::now();
    let mut acc: u64 = 0;
    let mut state: u64 = 12345678901;
    for i in 0..1_000_000u32 {
        state = (state.wrapping_mul(1103515245).wrapping_add(12345)) & 0x7FFFFFFF;
        let mut v = state + (i as u64) * 7;
        let mut len: usize = 0;
        if v == 0 {
            tmp[0] = 48;
            len = 1;
        } else {
            while v > 0 && len < 24 {
                let q = v / 10;
                let r = v - q * 10;
                tmp[len] = (48 + r) as u8;
                len += 1;
                v = q;
            }
        }
        for k in 0..len {
            acc = acc.wrapping_add((tmp[k] as u64) * ((k + 1) as u64));
        }
    }
    let elapsed_ns = t0.elapsed().as_nanos() as u64;

    println!("{}", elapsed_ns);
    println!("{}", acc);
}

/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Rust counterpart to bench/vex/structures/BinarySearchBench.vex (1M lookups).
 */

use std::time::Instant;

fn main() {
    let m: usize = 262_144;
    let queries: u32 = 1_000_000;
    let mut arr = vec![0u64; m];
    for i in 0..m {
        arr[i] = (i as u64) * 3 + (i as u64 & 1);
    }

    let t0 = Instant::now();
    let mut hits: u64 = 0;
    let mut idx_sum: u64 = 0;
    let mut state: u64 = 0x1234_5678_9ABC_DEF1;
    let mod_val = (m as u64) * 3;
    for _ in 0..queries {
        state = state
            .wrapping_mul(6_364_136_223_846_793_005)
            .wrapping_add(1_442_695_040_888_963_407);
        let target = (state >> 16) % mod_val;
        let mut lo: usize = 0;
        let mut hi: usize = m;
        while lo < hi {
            let mid = lo + ((hi - lo) >> 1);
            if arr[mid] < target {
                lo = mid + 1;
            } else {
                hi = mid;
            }
        }
        if lo < m && arr[lo] == target {
            hits += 1;
            idx_sum = idx_sum.wrapping_add(lo as u64);
        }
    }
    let elapsed_ns = t0.elapsed().as_nanos() as u64;

    let check = idx_sum ^ hits.wrapping_mul(1_000_003);
    println!("{}", elapsed_ns);
    println!("{}", check);
}

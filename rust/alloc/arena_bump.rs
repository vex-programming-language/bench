/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Rust counterpart to bench/vex/alloc/ArenaBumpBench.vex (1,000,000 bump allocs).
 */

use std::time::Instant;

fn main() {
    let slab_words: usize = 65_536;
    let mut slab = vec![0u64; slab_words];

    let t0 = Instant::now();
    let mut acc: u64 = 0;
    for r in 0..100u32 {
        let mut cursor: usize = 0;
        for i in 0..10_000u32 {
            let words = 2usize + ((i & 3) as usize);
            if cursor + words > slab_words {
                cursor = 0;
            }
            let tag = ((r as u64) * 10_000 + (i as u64)).wrapping_mul(1315423911);
            slab[cursor] = tag;
            slab[cursor + 1] = tag ^ (words as u64);
            cursor += words;
        }
        let limit = if cursor < slab_words { cursor } else { slab_words };
        let mut k: usize = 0;
        while k < limit {
            acc = acc.wrapping_add(slab[k]);
            k += 8;
        }
    }
    let elapsed_ns = t0.elapsed().as_nanos() as u64;

    println!("{}", elapsed_ns);
    println!("{}", acc);
}

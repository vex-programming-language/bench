/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Rust counterpart to bench/vex/buffer/RingBufferBench.vex (1,000,000 push+pop).
 */

use std::time::Instant;

fn main() {
    let cap: usize = 4096;
    let mask: usize = cap - 1;
    let mut ring = vec![0u64; cap];

    let t0 = Instant::now();
    let mut head: usize = 0;
    let mut tail: usize = 0;
    let mut acc: u64 = 0;
    let mut seq: u64 = 1;
    for burst in 0..15_625u32 {
        for _ in 0..64u32 {
            ring[head & mask] = seq.wrapping_mul(6364136223846793005).wrapping_add(1);
            head += 1;
            seq += 1;
        }
        for _ in 0..64u32 {
            acc = acc.wrapping_add(ring[tail & mask] ^ (burst as u64));
            tail += 1;
        }
    }
    let elapsed_ns = t0.elapsed().as_nanos() as u64;

    println!("{}", elapsed_ns);
    println!("{}", acc);
}

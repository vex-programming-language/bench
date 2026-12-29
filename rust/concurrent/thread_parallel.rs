/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Rust head-to-head counterpart to bench/concurrent/ThreadParallelBench.vex.
 */

use std::sync::atomic::{AtomicU64, Ordering};
use std::thread;
use std::time::Instant;

static SHARDS: [AtomicU64; 4] = [
    AtomicU64::new(0),
    AtomicU64::new(0),
    AtomicU64::new(0),
    AtomicU64::new(0),
];

fn run_work(seed: u64) -> u64 {
    let mut x = seed;
    for i in 0..2_000_000u32 {
        x = x.wrapping_mul(6364136223846793005).wrapping_add(1442695040888963407) ^ (i as u64);
    }
    x
}

fn main() {
    for s in &SHARDS {
        s.store(0, Ordering::Relaxed);
    }

    let t0 = Instant::now();
    let handles: Vec<_> = (0..4usize)
        .map(|idx| {
            thread::spawn(move || {
                let seed = ((idx as u64) + 1) * 101;
                SHARDS[idx].store(run_work(seed), Ordering::Release);
            })
        })
        .collect();

    for h in handles {
        h.join().unwrap();
    }
    let elapsed_ns = t0.elapsed().as_nanos() as u64;

    let s0 = SHARDS[0].load(Ordering::Acquire);
    let s1 = SHARDS[1].load(Ordering::Acquire);
    let s2 = SHARDS[2].load(Ordering::Acquire);
    let s3 = SHARDS[3].load(Ordering::Acquire);
    let check = s0 ^ s1 ^ s2 ^ s3;

    println!("{}", elapsed_ns);
    println!("{}", check);
    if s0 == 0 || s1 == 0 || s2 == 0 || s3 == 0 {
        std::process::exit(1);
    }
}

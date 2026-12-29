/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Rust counterpart to bench/vex/concurrent/FalseSharingBench.vex (1M ops).
 */

use std::sync::atomic::{AtomicU64, Ordering};
use std::thread;
use std::time::Instant;

fn main() {
    let counters: [AtomicU64; 4] = std::array::from_fn(|_| AtomicU64::new(0));
    let t0 = Instant::now();
    thread::scope(|s| {
        for idx in 0..4usize {
            let c = &counters[idx];
            s.spawn(move || {
                for _ in 0..250_000u32 {
                    c.fetch_add(1, Ordering::SeqCst);
                }
            });
        }
    });
    let elapsed_ns = t0.elapsed().as_nanos() as u64;
    let total: u64 = counters.iter().map(|c| c.load(Ordering::SeqCst)).sum();
    println!("{}", elapsed_ns);
    println!("{}", total);
    assert_eq!(total, 1_000_000);
}

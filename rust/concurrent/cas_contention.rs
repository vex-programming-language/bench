/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Rust counterpart to bench/vex/concurrent/CasContentionBench.vex (1M RMWs).
 */

use std::sync::atomic::{AtomicU64, Ordering};
use std::thread;
use std::time::Instant;

fn main() {
    let shared_sum = AtomicU64::new(0);
    let t0 = Instant::now();
    thread::scope(|s| {
        for _ in 0..4 {
            s.spawn(|| {
                for i in 0..250_000u32 {
                    shared_sum.fetch_add(((i & 3) + 1) as u64, Ordering::SeqCst);
                }
            });
        }
    });
    let elapsed_ns = t0.elapsed().as_nanos() as u64;
    let total = shared_sum.load(Ordering::SeqCst);
    println!("{}", elapsed_ns);
    println!("{}", total);
    assert_eq!(total, 2_500_000);
}

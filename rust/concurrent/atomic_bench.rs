/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Rust head-to-head counterpart to bench/concurrent/AtomicBench.vex.
 */

use std::sync::atomic::{AtomicU64, Ordering};
use std::thread;
use std::time::Instant;

static SHARED_COUNTER: AtomicU64 = AtomicU64::new(0);

fn main() {
    SHARED_COUNTER.store(0, Ordering::SeqCst);
    let t0 = Instant::now();

    let handles: Vec<_> = (0..4)
        .map(|_| {
            thread::spawn(|| {
                for _ in 0..250_000u32 {
                    SHARED_COUNTER.fetch_add(1, Ordering::SeqCst);
                }
            })
        })
        .collect();

    for h in handles {
        h.join().unwrap();
    }
    let elapsed_ns = t0.elapsed().as_nanos() as u64;
    let total = SHARED_COUNTER.load(Ordering::SeqCst);

    println!("{}", elapsed_ns);
    println!("{}", total);
    if total != 1_000_000 {
        std::process::exit(1);
    }
}

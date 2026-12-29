/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Rust counterpart to bench/vex/concurrent/BarrierSyncBench.vex (25k phases).
 */

use std::sync::atomic::{AtomicU64, Ordering};
use std::thread;
use std::time::Instant;

fn main() {
    let arrived = AtomicU64::new(0);
    let epoch = AtomicU64::new(0);
    let phase_sum = AtomicU64::new(0);

    let t0 = Instant::now();
    thread::scope(|s| {
        for _ in 0..4 {
            s.spawn(|| {
                let mut local: u64 = 0;
                for step in 0..25_000u32 {
                    let my_epoch = step as u64;
                    for k in 0..10u32 {
                        local += ((step + k) & 7) as u64;
                    }
                    let ord = arrived.fetch_add(1, Ordering::AcqRel);
                    if ord == 3 {
                        arrived.store(0, Ordering::Relaxed);
                        epoch.store(my_epoch + 1, Ordering::Release);
                    } else {
                        while epoch.load(Ordering::Acquire) <= my_epoch {}
                    }
                }
                phase_sum.fetch_add(local, Ordering::AcqRel);
            });
        }
    });
    let elapsed_ns = t0.elapsed().as_nanos() as u64;
    let total = phase_sum.load(Ordering::Acquire);
    println!("{}", elapsed_ns);
    println!("{}", total);
}

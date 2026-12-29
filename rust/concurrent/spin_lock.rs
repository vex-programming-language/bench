/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Rust counterpart to bench/vex/concurrent/SpinLockBench.vex (200k locks).
 */

use std::cell::UnsafeCell;
use std::sync::atomic::{AtomicU64, Ordering};
use std::thread;
use std::time::Instant;

struct SharedCounter(UnsafeCell<u64>);
unsafe impl Sync for SharedCounter {}

fn main() {
    let next_ticket = AtomicU64::new(0);
    let serving = AtomicU64::new(0);
    let protected = SharedCounter(UnsafeCell::new(0));

    let t0 = Instant::now();
    thread::scope(|s| {
        for _ in 0..4 {
            s.spawn(|| {
                for _ in 0..50_000u32 {
                    let ticket = next_ticket.fetch_add(1, Ordering::AcqRel);
                    while serving.load(Ordering::Acquire) != ticket {}
                    unsafe {
                        *protected.0.get() += 1;
                    }
                    serving.fetch_add(1, Ordering::Release);
                }
            });
        }
    });
    let elapsed_ns = t0.elapsed().as_nanos() as u64;
    let total = unsafe { *protected.0.get() };
    println!("{}", elapsed_ns);
    println!("{}", total);
    assert_eq!(total, 200_000);
}

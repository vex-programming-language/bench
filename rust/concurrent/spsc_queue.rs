/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Rust counterpart to bench/vex/concurrent/SpscQueueBench.vex (1M SPSC msgs).
 */

use std::sync::atomic::{AtomicU64, Ordering};
use std::thread;
use std::time::Instant;

fn main() {
    let head = AtomicU64::new(0);
    let tail = AtomicU64::new(0);
    let slots: [AtomicU64; 8] = std::array::from_fn(|_| AtomicU64::new(0));
    let out_sum = AtomicU64::new(0);

    let t0 = Instant::now();
    thread::scope(|s| {
        s.spawn(|| {
            for i in 0..1_000_000u64 {
                let t = tail.load(Ordering::Relaxed);
                while t - head.load(Ordering::Acquire) >= 8 {}
                slots[(t & 7) as usize].store(i + 1, Ordering::Relaxed);
                tail.store(t + 1, Ordering::Release);
            }
        });
        s.spawn(|| {
            let mut acc: u64 = 0;
            for _ in 0..1_000_000u64 {
                let h = head.load(Ordering::Relaxed);
                while tail.load(Ordering::Acquire) == h {}
                acc += slots[(h & 7) as usize].load(Ordering::Relaxed);
                head.store(h + 1, Ordering::Release);
            }
            out_sum.store(acc, Ordering::Release);
        });
    });
    let elapsed_ns = t0.elapsed().as_nanos() as u64;
    let total = out_sum.load(Ordering::Acquire);
    println!("{}", elapsed_ns);
    println!("{}", total);
    assert_eq!(total, 500_000_500_000);
}

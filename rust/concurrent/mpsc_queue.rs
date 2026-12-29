/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Rust counterpart to bench/vex/concurrent/MpscQueueBench.vex (1M MPSC msgs).
 */

use std::sync::atomic::{AtomicU64, Ordering};
use std::thread;
use std::time::Instant;

fn main() {
    let full: [AtomicU64; 4] = std::array::from_fn(|_| AtomicU64::new(0));
    let val: [AtomicU64; 4] = std::array::from_fn(|_| AtomicU64::new(0));
    let out_sum = AtomicU64::new(0);

    let t0 = Instant::now();
    thread::scope(|s| {
        for lane in 0..4usize {
            let f = &full[lane];
            let v = &val[lane];
            s.spawn(move || {
                for i in 0..250_000u64 {
                    while f.load(Ordering::Acquire) != 0 {}
                    v.store(i + 1, Ordering::Relaxed);
                    f.store(1, Ordering::Release);
                }
            });
        }
        s.spawn(|| {
            let mut acc: u64 = 0;
            let mut received: u32 = 0;
            while received < 1_000_000 {
                for lane in 0..4usize {
                    if full[lane].load(Ordering::Acquire) != 0 {
                        acc += val[lane].load(Ordering::Relaxed);
                        full[lane].store(0, Ordering::Release);
                        received += 1;
                    }
                }
            }
            out_sum.store(acc, Ordering::Release);
        });
    });
    let elapsed_ns = t0.elapsed().as_nanos() as u64;
    let total = out_sum.load(Ordering::Acquire);
    println!("{}", elapsed_ns);
    println!("{}", total);
    assert_eq!(total, 125_000_500_000);
}

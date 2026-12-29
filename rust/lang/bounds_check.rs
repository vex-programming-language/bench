/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Rust counterpart to bench/vex/lang/BoundsCheckBench.vex (1M loads).
 */

use std::hint::black_box;
use std::time::Instant;

#[inline(never)]
fn sum_bounded(arr: &[u64]) -> u64 {
    let mut acc: u64 = 0;
    for i in 0..arr.len() {
        acc = acc.wrapping_add(arr[i]);
    }
    acc
}

fn main() {
    let n: usize = 500_000;
    let mut buf = vec![0u64; n];
    for i in 0..n {
        buf[i] = (i as u64) * 13 + 7;
    }

    let t0 = Instant::now();
    let checked_sum = sum_bounded(black_box(&buf));
    let bounded_sum = sum_bounded(black_box(&buf));
    let elapsed_ns = t0.elapsed().as_nanos() as u64;

    println!("{}", elapsed_ns);
    println!("{}", checked_sum.wrapping_add(bounded_sum));
}

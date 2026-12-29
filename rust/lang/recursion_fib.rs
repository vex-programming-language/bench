/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Rust counterpart to bench/vex/lang/RecursionFibBench.vex (fib(28), 1.03M calls).
 */

use std::hint::black_box;
use std::time::Instant;

#[inline(never)]
fn fib(n: u32) -> u64 {
    if n <= 1 {
        return n as u64;
    }
    fib(n - 1) + fib(n - 2)
}

fn main() {
    let n = black_box(28u32);
    let t0 = Instant::now();
    let ans = fib(n);
    let elapsed_ns = t0.elapsed().as_nanos() as u64;

    println!("{}", elapsed_ns);
    println!("{}", ans);
    assert_eq!(ans, 317_811);
}

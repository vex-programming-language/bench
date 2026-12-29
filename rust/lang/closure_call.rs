/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Rust counterpart to bench/vex/lang/ClosureCallBench.vex (1M indirect calls).
 */

use std::hint::black_box;
use std::time::Instant;

#[inline(never)] fn fn0(acc: u64, x: u64) -> u64 { acc.wrapping_add(x.wrapping_mul(5)).wrapping_add(3) }
#[inline(never)] fn fn1(acc: u64, x: u64) -> u64 { acc ^ x.wrapping_mul(7).wrapping_add(19) }
#[inline(never)] fn fn2(acc: u64, x: u64) -> u64 { acc.wrapping_mul(5).wrapping_add(x >> 1) }
#[inline(never)] fn fn3(acc: u64, x: u64) -> u64 { (acc ^ (acc >> 7)).wrapping_add(x) }

fn main() {
    let fns: [fn(u64, u64) -> u64; 4] = black_box([fn0, fn1, fn2, fn3]);
    let t0 = Instant::now();
    let mut acc: u64 = 17;
    for i in 0..1_000_000usize {
        acc = fns[i & 3](acc, i as u64);
    }
    let elapsed_ns = t0.elapsed().as_nanos() as u64;
    println!("{}", elapsed_ns);
    println!("{}", acc);
}

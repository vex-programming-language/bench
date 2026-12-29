/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Rust counterpart to bench/vex/lang/VirtualDispatchBench.vex (1M vcalls).
 */

use std::hint::black_box;
use std::time::Instant;

trait DispatchOp {
    fn apply(&self, acc: u64, x: u64) -> u64;
}

struct OpAdd;
struct OpXor;
struct OpMul;
struct OpShift;

impl DispatchOp for OpAdd {
    #[inline(never)]
    fn apply(&self, acc: u64, x: u64) -> u64 { acc.wrapping_add(x).wrapping_add(7) }
}
impl DispatchOp for OpXor {
    #[inline(never)]
    fn apply(&self, acc: u64, x: u64) -> u64 { acc ^ x.wrapping_mul(3).wrapping_add(11) }
}
impl DispatchOp for OpMul {
    #[inline(never)]
    fn apply(&self, acc: u64, x: u64) -> u64 { acc.wrapping_mul(3).wrapping_add(x) }
}
impl DispatchOp for OpShift {
    #[inline(never)]
    fn apply(&self, acc: u64, x: u64) -> u64 { (acc ^ (acc >> 5)).wrapping_add(x) }
}

fn main() {
    let a = OpAdd;
    let b = OpXor;
    let c = OpMul;
    let d = OpShift;
    let ops: [&dyn DispatchOp; 4] = black_box([&a, &b, &c, &d]);

    let t0 = Instant::now();
    let mut acc: u64 = 1;
    for i in 0..1_000_000usize {
        acc = ops[i & 3].apply(acc, i as u64);
    }
    let elapsed_ns = t0.elapsed().as_nanos() as u64;

    println!("{}", elapsed_ns);
    println!("{}", acc);
}

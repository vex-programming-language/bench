/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Rust counterpart to bench/vex/alloc/AllocBench.vex (1,000,000 objects).
 */

use std::hint::black_box;
use std::time::Instant;

struct AllocNode {
    a: u64,
    b: u64,
    c: u64,
}

#[inline(never)]
fn make_node(a: u64, b: u64, c: u64) -> Box<AllocNode> {
    Box::new(AllocNode { a, b, c })
}

#[inline(never)]
fn mix_and_free(node: Box<AllocNode>) -> u64 {
    (node.a ^ node.b).wrapping_add(node.c)
}

fn main() {
    let t0 = Instant::now();
    let mut acc: u64 = 0;
    for i in 0..1_000_000u32 {
        let v = i as u64;
        let node = make_node(v * 3 + 1, v * 7 + 5, v * 11 + 9);
        acc = acc.wrapping_add(mix_and_free(black_box(node)));
    }
    let elapsed_ns = t0.elapsed().as_nanos() as u64;

    println!("{}", elapsed_ns);
    println!("{}", acc);
}

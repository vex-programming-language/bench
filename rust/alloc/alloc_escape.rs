/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Rust counterpart to bench/vex/alloc/AllocEscapeBench.vex (1,000,000 escaping objects).
 */

use std::time::Instant;

struct EscapeNode {
    a: u64,
    b: u64,
    c: u64,
}

fn main() {
    let batch: usize = 10_000;
    let rounds: usize = 100;
    let mut slots: Vec<Box<EscapeNode>> = Vec::with_capacity(batch);

    let t0 = Instant::now();
    let mut acc: u64 = 0;
    for r in 0..rounds {
        let base = (r as u64) * (batch as u64);
        for i in 0..batch {
            let v = base + (i as u64);
            slots.push(Box::new(EscapeNode {
                a: v * 3 + 1,
                b: v * 7 + 5,
                c: v * 11 + 9,
            }));
        }
        for node in slots.drain(..) {
            acc = acc.wrapping_add((node.a ^ node.b).wrapping_add(node.c));
        }
    }
    let elapsed_ns = t0.elapsed().as_nanos() as u64;

    println!("{}", elapsed_ns);
    println!("{}", acc);
}

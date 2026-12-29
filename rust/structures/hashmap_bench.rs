/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Rust counterpart to bench/vex/structures/HashMapBench.vex (1,000,000 ops).
 */

use std::hint::black_box;
use std::time::Instant;

#[inline(never)]
fn run_table(keys: &mut [u64], vals: &mut [u64], mask: usize) -> u64 {
    for i in 0..500_000u64 {
        let k = i.wrapping_mul(2654435761).wrapping_add(1);
        let v = i.wrapping_mul(17).wrapping_add(3);
        let mut idx = ((k ^ (k >> 16)) as usize) & mask;
        while keys[idx] != 0 && keys[idx] != k {
            idx = (idx + 1) & mask;
        }
        keys[idx] = k;
        vals[idx] = v;
    }
    let mut found_sum: u64 = 0;
    for i in 0..500_000u64 {
        let k = i.wrapping_mul(2654435761).wrapping_add(1);
        let mut idx = ((k ^ (k >> 16)) as usize) & mask;
        while keys[idx] != 0 {
            if keys[idx] == k {
                found_sum = found_sum.wrapping_add(vals[idx]);
                break;
            }
            idx = (idx + 1) & mask;
        }
    }
    found_sum
}

fn main() {
    let cap: usize = 1_048_576;
    let mask = cap - 1;
    let mut keys = vec![0u64; cap];
    let mut vals = vec![0u64; cap];

    let t0 = Instant::now();
    let check = run_table(black_box(&mut keys), black_box(&mut vals), mask);
    let elapsed_ns = t0.elapsed().as_nanos() as u64;

    println!("{}", elapsed_ns);
    println!("{}", check);
}

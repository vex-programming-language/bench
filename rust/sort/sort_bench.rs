/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Rust counterpart to bench/vex/sort/SortBench.vex (1,000,000 u32 radix sort).
 */

use std::hint::black_box;
use std::time::Instant;

#[inline(never)]
fn radix_pass(src: &[u32], dst: &mut [u32], counts: &mut [u32; 256], shift: u32) {
    for c in counts.iter_mut() {
        *c = 0;
    }
    for &v in src {
        let bucket = ((v >> shift) & 255) as usize;
        counts[bucket] += 1;
    }
    let mut sum: u32 = 0;
    for c in counts.iter_mut() {
        let cur = *c;
        *c = sum;
        sum += cur;
    }
    for &v in src {
        let bucket = ((v >> shift) & 255) as usize;
        let pos = counts[bucket] as usize;
        dst[pos] = v;
        counts[bucket] = (pos as u32) + 1;
    }
}

fn main() {
    let n: usize = 1_000_000;
    let mut a = vec![0u32; n];
    let mut b = vec![0u32; n];
    let mut counts = [0u32; 256];

    let mut x: u32 = 2463534242;
    for i in 0..n {
        x ^= x << 13;
        x ^= x >> 17;
        x ^= x << 5;
        a[i] = x;
    }

    let t0 = Instant::now();
    radix_pass(black_box(&a), &mut b, &mut counts, 0);
    radix_pass(&b, &mut a, &mut counts, 8);
    radix_pass(&a, &mut b, &mut counts, 16);
    radix_pass(&b, &mut a, &mut counts, 24);
    let elapsed_ns = t0.elapsed().as_nanos() as u64;

    let mut sorted = true;
    for i in 1..n {
        if a[i] < a[i - 1] {
            sorted = false;
            break;
        }
    }
    let check = (a[0] as u64) + (a[500_000] as u64) + (a[999_999] as u64);
    println!("{}", elapsed_ns);
    println!("{}", check);
    if !sorted {
        std::process::exit(1);
    }
}

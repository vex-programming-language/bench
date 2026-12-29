/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Rust counterpart to bench/vex/sort/MergeSortBench.vex (1M u64 merge sort).
 */

use std::time::Instant;

fn main() {
    let n: usize = 1_000_000;
    let mut a = vec![0u64; n];
    let mut b = vec![0u64; n];

    let mut state: u64 = 0x517C_C1B7_2722_0A95;
    for i in 0..n {
        state = state
            .wrapping_mul(6_364_136_223_846_793_005)
            .wrapping_add(1_442_695_040_888_963_407);
        a[i] = state;
    }

    let t0 = Instant::now();
    let mut width: usize = 1;
    let mut parity: u32 = 0;
    while width < n {
        let (src, dst) = if parity == 0 { (&a, &mut b) } else { (&b, &mut a) };
        let mut left: usize = 0;
        while left < n {
            let mid = (left + width).min(n);
            let right = (left + width * 2).min(n);
            let mut i = left;
            let mut j = mid;
            let mut k = left;
            while i < mid && j < right {
                if src[i] <= src[j] {
                    dst[k] = src[i];
                    i += 1;
                } else {
                    dst[k] = src[j];
                    j += 1;
                }
                k += 1;
            }
            while i < mid {
                dst[k] = src[i];
                i += 1;
                k += 1;
            }
            while j < right {
                dst[k] = src[j];
                j += 1;
                k += 1;
            }
            left = right;
        }
        parity = 1 - parity;
        width *= 2;
    }
    let elapsed_ns = t0.elapsed().as_nanos() as u64;

    let out = if parity == 0 { &a } else { &b };
    let mut sorted_ok: u64 = 1;
    let mut acc: u64 = out[0];
    for i in 1..n {
        if out[i - 1] > out[i] {
            sorted_ok = 0;
        }
        if (i & 1023) == 0 {
            acc ^= out[i].wrapping_add(i as u64);
        }
    }
    let check = (acc ^ out[n - 1]).wrapping_add(sorted_ok);

    println!("{}", elapsed_ns);
    println!("{}", check);
}

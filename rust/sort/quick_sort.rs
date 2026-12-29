/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Rust counterpart to bench/vex/sort/QuickSortBench.vex (1M u64 quicksort).
 */

use std::time::Instant;

fn main() {
    let n: usize = 1_000_000;
    let stack_cap: usize = 256;
    let mut arr = vec![0u64; n];
    let mut st_lo = [0usize; 256];
    let mut st_hi = [0usize; 256];

    let mut state: u64 = 0x9E37_79B9_7F4A_7C15;
    for i in 0..n {
        state = state
            .wrapping_mul(6_364_136_223_846_793_005)
            .wrapping_add(1_442_695_040_888_963_407);
        arr[i] = state;
    }

    let t0 = Instant::now();
    let mut top: usize = 1;
    st_lo[0] = 0;
    st_hi[0] = n - 1;

    while top > 0 {
        top -= 1;
        let lo = st_lo[top];
        let hi = st_hi[top];
        if lo >= hi || hi >= n {
            continue;
        }
        let mid = lo + ((hi - lo) >> 1);
        let pivot = arr[mid];
        let mut i = lo;
        let mut j = hi;
        while i <= j {
            while i < n && arr[i] < pivot {
                i += 1;
            }
            while j < n && arr[j] > pivot {
                if j == 0 {
                    break;
                }
                j -= 1;
            }
            if i <= j {
                arr.swap(i, j);
                i += 1;
                if j == 0 {
                    break;
                }
                j -= 1;
            }
        }
        if lo < j && hi > i {
            let left_len = j - lo;
            let right_len = hi - i;
            if left_len > right_len {
                if top < stack_cap { st_lo[top] = lo; st_hi[top] = j; top += 1; }
                if top < stack_cap { st_lo[top] = i; st_hi[top] = hi; top += 1; }
            } else {
                if top < stack_cap { st_lo[top] = i; st_hi[top] = hi; top += 1; }
                if top < stack_cap { st_lo[top] = lo; st_hi[top] = j; top += 1; }
            }
        } else if lo < j {
            if top < stack_cap { st_lo[top] = lo; st_hi[top] = j; top += 1; }
        } else if i < hi {
            if top < stack_cap { st_lo[top] = i; st_hi[top] = hi; top += 1; }
        }
    }
    let elapsed_ns = t0.elapsed().as_nanos() as u64;

    let mut sorted_ok: u64 = 1;
    let mut acc: u64 = arr[0];
    for i in 1..n {
        if arr[i - 1] > arr[i] {
            sorted_ok = 0;
        }
        if (i & 1023) == 0 {
            acc ^= arr[i].wrapping_add(i as u64);
        }
    }
    let check = (acc ^ arr[n - 1]).wrapping_add(sorted_ok);

    println!("{}", elapsed_ns);
    println!("{}", check);
}

/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Rust head-to-head counterpart to bench/cpu/BoundedSumBench.vex.
 */

use std::hint::black_box;
use std::time::Instant;

#[inline(never)]
fn sum_bounded(arr: &[i32]) -> i64 {
    let mut total: i64 = 0;
    for &x in arr {
        total += x as i64;
    }
    total
}

fn main() {
    let n: usize = 65536;
    let mut buf: Vec<i32> = Vec::with_capacity(n);
    for i in 0..n {
        buf.push(((i * 7 + 3) & 1023) as i32);
    }

    let t0 = Instant::now();
    let mut acc: i64 = 0;
    for _ in 0..256 {
        acc += sum_bounded(black_box(&buf[..n]));
    }

    let mut v: [f32; 4] = [0.0, 0.0, 0.0, 0.0];
    let step: [f32; 4] = [0.25, 0.5, 0.75, 1.0];
    for _ in 0..2_000_000u32 {
        v[0] += step[0];
        v[1] += step[1];
        v[2] += step[2];
        v[3] += step[3];
    }
    let elapsed_ns = t0.elapsed().as_nanos() as u64;

    let vec_sum = (v[0] as i64) + (v[1] as i64) + (v[2] as i64) + (v[3] as i64);
    println!("{}", elapsed_ns);
    println!("{}", acc + vec_sum);
}

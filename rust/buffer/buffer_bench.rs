/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Rust counterpart to bench/vex/buffer/BufferBench.vex (1,000,000 bytes).
 */

use std::hint::black_box;
use std::time::Instant;

#[inline(never)]
fn transform_and_hash(src: &[u8], dst: &mut [u8]) -> u64 {
    let n = src.len().min(dst.len());
    for i in 0..n {
        dst[i] = (((src[i] as u32) ^ ((i as u32) & 255)).wrapping_add(1)) as u8;
    }
    let mut acc: u64 = 0;
    for &b in &dst[..n] {
        acc = acc.wrapping_mul(31).wrapping_add(b as u64);
    }
    acc
}

fn main() {
    let n: usize = 1_000_000;
    let mut src = vec![0u8; n];
    let mut dst = vec![0u8; n];
    for i in 0..n {
        src[i] = ((i * 13 + 7) & 255) as u8;
    }

    let t0 = Instant::now();
    let check = transform_and_hash(black_box(&src), black_box(&mut dst));
    let elapsed_ns = t0.elapsed().as_nanos() as u64;

    println!("{}", elapsed_ns);
    println!("{}", check);
}

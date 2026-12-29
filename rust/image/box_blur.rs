/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Rust counterpart to bench/vex/image/BoxBlurBench.vex (1M px 3x3 box blur).
 */

use std::time::Instant;

fn main() {
    let w: usize = 1000;
    let h: usize = 1000;
    let n: usize = w * h;
    let mut src = vec![0u8; n];
    let mut dst = vec![0u8; n];
    for i in 0..n {
        let v = ((i * 73 + 19) & 255) as u8;
        src[i] = v;
        dst[i] = v;
    }

    let t0 = Instant::now();
    for y in 1..(h - 1) {
        let row = y * w;
        let up = row - w;
        let dn = row + w;
        for x in 1..(w - 1) {
            let sum = src[up + x - 1] as u32 + src[up + x] as u32 + src[up + x + 1] as u32
                + src[row + x - 1] as u32 + src[row + x] as u32 + src[row + x + 1] as u32
                + src[dn + x - 1] as u32 + src[dn + x] as u32 + src[dn + x + 1] as u32;
            dst[row + x] = (sum / 9) as u8;
        }
    }
    let elapsed_ns = t0.elapsed().as_nanos() as u64;

    let mut acc: u64 = 0;
    for i in 0..n {
        acc = acc.wrapping_add((dst[i] as u64) * ((i & 255) as u64 + 1));
    }

    println!("{}", elapsed_ns);
    println!("{}", acc);
}

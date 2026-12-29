/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Rust counterpart to bench/vex/image/SobelEdgeBench.vex (1M px Sobel).
 */

use std::time::Instant;

fn main() {
    let w: usize = 1000;
    let h: usize = 1000;
    let n: usize = w * h;
    let mut src = vec![0u8; n];
    let mut dst = vec![0u8; n];
    for y in 0..h {
        let row = y * w;
        for x in 0..w {
            src[row + x] = (((x * 5 + y * 11) ^ (x >> 2)) & 255) as u8;
        }
    }

    let t0 = Instant::now();
    for y in 1..(h - 1) {
        let row = y * w;
        let up = row - w;
        let dn = row + w;
        for x in 1..(w - 1) {
            let tl = src[up + x - 1] as i32;
            let tc = src[up + x] as i32;
            let tr = src[up + x + 1] as i32;
            let ml = src[row + x - 1] as i32;
            let mr = src[row + x + 1] as i32;
            let bl = src[dn + x - 1] as i32;
            let bc = src[dn + x] as i32;
            let br = src[dn + x + 1] as i32;
            let gx = ((tr + 2 * mr + br) - (tl + 2 * ml + bl)).abs();
            let gy = ((bl + 2 * bc + br) - (tl + 2 * tc + tr)).abs();
            dst[row + x] = (gx + gy).min(255) as u8;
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

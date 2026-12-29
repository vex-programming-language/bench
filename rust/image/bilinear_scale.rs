/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Rust counterpart to bench/vex/image/BilinearScaleBench.vex (1M px scale).
 */

use std::time::Instant;

fn main() {
    let sw: usize = 512;
    let sh: usize = 512;
    let sn: usize = sw * sh;
    let dw: usize = 1000;
    let dh: usize = 1000;
    let dn: usize = dw * dh;
    let mut src = vec![0u8; sn];
    let mut dst = vec![0u8; dn];
    for y in 0..sh {
        let row = y * sw;
        for x in 0..sw {
            src[row + x] = ((x * 3 + y * 7) & 255) as u8;
        }
    }

    let t0 = Instant::now();
    let step_x = ((sw - 1) << 8) / dw;
    let step_y = ((sh - 1) << 8) / dh;
    for dy in 0..dh {
        let sy_fixed = dy * step_y;
        let sy = sy_fixed >> 8;
        let fy = (sy_fixed & 255) as u32;
        let iy = 256 - fy;
        let r0 = sy * sw;
        let r1 = (sy + 1) * sw;
        let out_row = dy * dw;
        for dx in 0..dw {
            let sx_fixed = dx * step_x;
            let sx = sx_fixed >> 8;
            let fx = (sx_fixed & 255) as u32;
            let ix = 256 - fx;
            let p00 = src[r0 + sx] as u32;
            let p10 = src[r0 + sx + 1] as u32;
            let p01 = src[r1 + sx] as u32;
            let p11 = src[r1 + sx + 1] as u32;
            let top = p00 * ix + p10 * fx;
            let bot = p01 * ix + p11 * fx;
            dst[out_row + dx] = ((top * iy + bot * fy) >> 16) as u8;
        }
    }
    let elapsed_ns = t0.elapsed().as_nanos() as u64;

    let mut acc: u64 = 0;
    for i in 0..dn {
        acc = acc.wrapping_add((dst[i] as u64) * ((i & 255) as u64 + 1));
    }

    println!("{}", elapsed_ns);
    println!("{}", acc);
}

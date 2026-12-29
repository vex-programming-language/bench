/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Rust counterpart to bench/vex/image/ImageBlendBench.vex (1,000,000 pixels).
 */

use std::hint::black_box;
use std::time::Instant;

#[inline(never)]
fn blend_pixels(fg: &[u32], bg: &[u32], out: &mut [u32]) -> u64 {
    let n = fg.len().min(bg.len()).min(out.len());
    let mut luma_sum: u64 = 0;
    for i in 0..n {
        let f = fg[i];
        let b = bg[i];
        let a = (f >> 24) & 255;
        let inv_a = 255 - a;
        let fr = f & 255;
        let fg_c = (f >> 8) & 255;
        let fb = (f >> 16) & 255;
        let br = b & 255;
        let bg_c = (b >> 8) & 255;
        let bb = (b >> 16) & 255;
        let r = (fr * a + br * inv_a) >> 8;
        let g = (fg_c * a + bg_c * inv_a) >> 8;
        let bl = (fb * a + bb * inv_a) >> 8;
        out[i] = r | (g << 8) | (bl << 16) | (255u32 << 24);
        luma_sum += ((r * 77 + g * 150 + bl * 29) >> 8) as u64;
    }
    luma_sum
}

fn main() {
    let n: usize = 1_000_000;
    let mut fg = vec![0u32; n];
    let mut bg = vec![0u32; n];
    let mut out = vec![0u32; n];
    for i in 0..n {
        let iu = i as u32;
        let r = (iu * 5) & 255;
        let g = (iu * 11 + 17) & 255;
        let bl = (iu * 19 + 31) & 255;
        let a = (iu * 7 + 64) & 255;
        fg[i] = r | (g << 8) | (bl << 16) | (a << 24);
        bg[i] = ((255 - r) & 255) | (((255 - g) & 255) << 8) | (((255 - bl) & 255) << 16) | (255u32 << 24);
    }

    let t0 = Instant::now();
    let check = blend_pixels(black_box(&fg), black_box(&bg), black_box(&mut out));
    let elapsed_ns = t0.elapsed().as_nanos() as u64;

    println!("{}", elapsed_ns);
    println!("{}", check);
}

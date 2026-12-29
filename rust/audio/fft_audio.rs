/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Rust counterpart to bench/vex/audio/FftAudioBench.vex (220x512 STFT).
 */

use std::time::Instant;

fn main() {
    let n: usize = 512;
    let frames: u32 = 220;
    let mut win = [0.0f64; 512];
    let mut pcm = [0.0f64; 512];
    let mut re = [0.0f64; 512];
    let mut im = [0.0f64; 512];
    let mut tw_cos = [0.0f64; 512];
    let mut tw_sin = [0.0f64; 512];
    let mut bitrev = [0usize; 512];

    let two_pi = 6.283_185_307_179_586f64;
    for i in 0..n {
        win[i] = 0.5 - 0.5 * (two_pi * (i as f64) / 512.0).cos();
        pcm[i] = (two_pi * 7.0 * (i as f64) / 512.0).sin()
            + 0.5 * (two_pi * 23.0 * (i as f64) / 512.0).cos();
        let mut r = 0usize;
        let mut x = i;
        for _ in 0..9 {
            r = (r << 1) | (x & 1);
            x >>= 1;
        }
        bitrev[i] = r;
        tw_cos[i] = (-two_pi * (i as f64) / 512.0).cos();
        tw_sin[i] = (-two_pi * (i as f64) / 512.0).sin();
    }

    let t0 = Instant::now();
    let mut total_energy = 0.0f64;
    for f in 0..frames {
        let gain = 1.0 + ((f & 7) as f64) * 0.0625;
        for i in 0..n {
            let rev = bitrev[i];
            re[rev] = pcm[i] * win[i] * gain;
            im[rev] = 0.0;
        }
        let mut len = 2usize;
        while len <= n {
            let half = len >> 1;
            let step = n / len;
            let mut base = 0usize;
            while base < n {
                for j in 0..half {
                    let tw = j * step;
                    let i0 = base + j;
                    let i1 = i0 + half;
                    let (wr, wi) = (tw_cos[tw], tw_sin[tw]);
                    let tr = wr * re[i1] - wi * im[i1];
                    let ti = wr * im[i1] + wi * re[i1];
                    let (ur, ui) = (re[i0], im[i0]);
                    re[i0] = ur + tr; im[i0] = ui + ti;
                    re[i1] = ur - tr; im[i1] = ui - ti;
                }
                base += len;
            }
            len <<= 1;
        }
        for k in 0..256 {
            total_energy += re[k] * re[k] + im[k] * im[k];
        }
    }
    let elapsed_ns = t0.elapsed().as_nanos() as u64;

    let check = (total_energy * 0.25) as i64;
    println!("{}", elapsed_ns);
    println!("{}", check);
}

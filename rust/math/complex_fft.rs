/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Rust counterpart to bench/vex/math/ComplexFftBench.vex (1,024,000 butterflies).
 */

use std::time::Instant;

fn main() {
    let n: usize = 1024;
    let mut re = vec![0.0f64; n];
    let mut im = vec![0.0f64; n];
    let mut tw_re = vec![0.0f64; n];
    let mut tw_im = vec![0.0f64; n];

    for i in 0..n {
        let ang = -6.28318530717958647692 * (i as f64) / (n as f64);
        tw_re[i] = ang.cos();
        tw_im[i] = ang.sin();
    }

    let t0 = Instant::now();
    let mut acc: f64 = 0.0;
    for round in 0..200u32 {
        let phase = ((round & 15) as f64) * 0.05;
        for i in 0..n {
            re[i] = ((((i as u32) * 7 + round) & 63) as f64) * 0.03125 - 1.0 + phase;
            im[i] = 0.0;
        }

        let mut j: usize = 0;
        for i in 1..n {
            let mut bit = n >> 1;
            while (j & bit) != 0 {
                j ^= bit;
                bit >>= 1;
            }
            j ^= bit;
            if i < j {
                re.swap(i, j);
                im.swap(i, j);
            }
        }

        let mut len: usize = 2;
        while len <= n {
            let half = len >> 1;
            let step = n / len;
            let mut base = 0;
            while base < n {
                let mut tw_idx = 0;
                for k in 0..half {
                    let u_idx = base + k;
                    let v_idx = u_idx + half;
                    let wr = tw_re[tw_idx];
                    let wi = tw_im[tw_idx];
                    let vr = re[v_idx] * wr - im[v_idx] * wi;
                    let vi = re[v_idx] * wi + im[v_idx] * wr;
                    let ur = re[u_idx];
                    let ui = im[u_idx];
                    re[u_idx] = ur + vr;
                    im[u_idx] = ui + vi;
                    re[v_idx] = ur - vr;
                    im[v_idx] = ui - vi;
                    tw_idx += step;
                }
                base += len;
            }
            len <<= 1;
        }
        acc += re[0] + re[17] + im[33] + re[511];
    }
    let elapsed_ns = t0.elapsed().as_nanos() as u64;

    let check = (acc * 100.0) as i64;
    println!("{}", elapsed_ns);
    println!("{}", check);
}

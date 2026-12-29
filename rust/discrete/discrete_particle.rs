/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Rust std::thread counterpart to bench/vex/discrete/DiscreteParticleBench.vex (1M updates).
 */

use std::thread;
use std::time::Instant;

fn main() {
    let n: usize = 250_000;
    let workers: usize = 4;
    let mut px = vec![0.0f32; n];
    let mut py = vec![0.0f32; n];
    let mut vx = vec![0.0f32; n];
    let mut vy = vec![0.0f32; n];
    for i in 0..n {
        px[i] = ((i & 255) as f32) * 0.1;
        py[i] = (((i >> 4) & 255) as f32) * 0.05 + 0.1;
        vx[i] = (((i * 7) & 63) as f32) * 0.05 - 1.5;
        vy[i] = (((i * 11) & 63) as f32) * 0.05 - 1.0;
    }

    let t0 = Instant::now();
    let chunk = n / workers;
    let dt: f32 = 0.016;
    for _ in 0..4u32 {
        thread::scope(|s| {
            let mut px_rest = px.as_mut_slice();
            let mut py_rest = py.as_mut_slice();
            let mut vx_rest = vx.as_mut_slice();
            let mut vy_rest = vy.as_mut_slice();
            for w in 0..workers {
                let start = w * chunk;
                let len = if w + 1 == workers { n - start } else { chunk };
                let (px_s, px_n) = px_rest.split_at_mut(len);
                let (py_s, py_n) = py_rest.split_at_mut(len);
                let (vx_s, vx_n) = vx_rest.split_at_mut(len);
                let (vy_s, vy_n) = vy_rest.split_at_mut(len);
                px_rest = px_n;
                py_rest = py_n;
                vx_rest = vx_n;
                vy_rest = vy_n;
                s.spawn(move || {
                    for i in 0..len {
                        let nvx = vx_s[i] * 0.995f32;
                        let mut nvy = vy_s[i] - 9.81f32 * dt;
                        let npx = px_s[i] + nvx * dt;
                        let mut npy = py_s[i] + nvy * dt;
                        if npy < 0.0f32 {
                            npy = 0.0f32 - npy;
                            nvy = (0.0f32 - nvy) * 0.8f32;
                        }
                        px_s[i] = npx;
                        py_s[i] = npy;
                        vx_s[i] = nvx;
                        vy_s[i] = nvy;
                    }
                });
            }
        });
    }
    let elapsed_ns = t0.elapsed().as_nanos() as u64;

    let mut sum: f64 = 0.0;
    for i in 0..n {
        sum += px[i] as f64 + py[i] as f64;
    }

    let checksum = (sum * 10.0) as i64;
    println!("{}", elapsed_ns);
    println!("{}", checksum);
}

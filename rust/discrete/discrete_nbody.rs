/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Rust std::thread counterpart to bench/vex/discrete/DiscreteNBodyBench.vex (1M pairs).
 */

use std::thread;
use std::time::Instant;

fn main() {
    let n: usize = 1000;
    let workers: usize = 4;
    let mut px = vec![0.0f32; n];
    let mut py = vec![0.0f32; n];
    let mut pz = vec![0.0f32; n];
    let mut ax = vec![0.0f32; n];
    let mut ay = vec![0.0f32; n];
    let mut az = vec![0.0f32; n];

    for i in 0..n {
        px[i] = (((i * 13) & 255) as f32) * 0.05 - 6.4;
        py[i] = (((i * 29 + 7) & 255) as f32) * 0.05 - 6.4;
        pz[i] = (((i * 43 + 11) & 255) as f32) * 0.05 - 6.4;
    }

    let t0 = Instant::now();
    let chunk = n / workers;
    thread::scope(|s| {
        let px_ref = px.as_slice();
        let py_ref = py.as_slice();
        let pz_ref = pz.as_slice();
        let mut ax_rest = ax.as_mut_slice();
        let mut ay_rest = ay.as_mut_slice();
        let mut az_rest = az.as_mut_slice();
        for w in 0..workers {
            let start = w * chunk;
            let len = if w + 1 == workers { n - start } else { chunk };
            let (ax_slice, ax_next) = ax_rest.split_at_mut(len);
            let (ay_slice, ay_next) = ay_rest.split_at_mut(len);
            let (az_slice, az_next) = az_rest.split_at_mut(len);
            ax_rest = ax_next;
            ay_rest = ay_next;
            az_rest = az_next;
            s.spawn(move || {
                for local in 0..len {
                    let gid = start + local;
                    let xi = px_ref[gid];
                    let yi = py_ref[gid];
                    let zi = pz_ref[gid];
                    let mut fx = 0.0f32;
                    let mut fy = 0.0f32;
                    let mut fz = 0.0f32;
                    for j in 0..n {
                        let dx = px_ref[j] - xi;
                        let dy = py_ref[j] - yi;
                        let dz = pz_ref[j] - zi;
                        let dist2 = dx * dx + dy * dy + dz * dz + 0.01f32;
                        let inv = 1.0f32 / dist2.sqrt();
                        let inv3 = inv * inv * inv;
                        fx += dx * inv3;
                        fy += dy * inv3;
                        fz += dz * inv3;
                    }
                    ax_slice[local] = fx;
                    ay_slice[local] = fy;
                    az_slice[local] = fz;
                }
            });
        }
    });
    let elapsed_ns = t0.elapsed().as_nanos() as u64;

    let mut sum: f64 = 0.0;
    for i in 0..n {
        sum += ax[i] as f64 + ay[i] as f64 + az[i] as f64;
    }

    let checksum = (sum * 100.0) as i64;
    println!("{}", elapsed_ns);
    println!("{}", checksum);
}

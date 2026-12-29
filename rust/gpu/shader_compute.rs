/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Rust std::thread counterpart to bench/vex/gpu/ShaderComputeBench.vex (16 x 262k lanes).
 */

use std::thread;
use std::time::Instant;

fn main() {
    let count: usize = 262_144;
    let workers: usize = 4;
    let mut a = vec![0.0f32; count];
    let mut b = vec![0.0f32; count];
    let mut out = vec![0.0f32; count];

    for i in 0..count {
        a[i] = ((i & 255) as f32) * 0.0625;
        b[i] = (((i + 17) & 255) as f32) * 0.125;
    }

    let t0 = Instant::now();
    let chunk = count / workers;
    let gain: f32 = 1.5;
    for _ in 0..16u32 {
        thread::scope(|s| {
            let mut out_rest = out.as_mut_slice();
            for w in 0..workers {
                let start = w * chunk;
                let len = if w + 1 == workers { count - start } else { chunk };
                let (out_slice, next) = out_rest.split_at_mut(len);
                out_rest = next;
                let a_slice = &a[start..start + len];
                let b_slice = &b[start..start + len];
                s.spawn(move || {
                    for i in 0..len {
                        let v = a_slice[i] * gain + b_slice[i];
                        out_slice[i] = v * 0.5 + 1.0;
                    }
                });
            }
        });
    }
    let elapsed_ns = t0.elapsed().as_nanos() as u64;

    let mut checksum: i64 = 0;
    for &v in &out {
        checksum += (v * 64.0) as i64;
    }

    println!("{}", elapsed_ns);
    println!("{}", checksum);
}

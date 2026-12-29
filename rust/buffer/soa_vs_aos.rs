/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Rust counterpart to bench/vex/buffer/SoaVsAosBench.vex (1M SoA + AoS records).
 */

use std::time::Instant;

fn main() {
    let n: usize = 500_000;
    let mut sx = vec![0.0f32; n];
    let mut sy = vec![0.0f32; n];
    let mut sz = vec![0.0f32; n];
    let mut sw = vec![0.0f32; n];
    let mut aos = vec![0.0f32; n * 4];

    for i in 0..n {
        let x = ((i & 63) as f32) * 0.0625;
        let y = (((i + 7) & 63) as f32) * 0.125;
        let z = (((i + 19) & 63) as f32) * 0.25;
        let w = (((i + 31) & 63) as f32) * 0.5;
        sx[i] = x;
        sy[i] = y;
        sz[i] = z;
        sw[i] = w;
        let b = i * 4;
        aos[b] = x;
        aos[b + 1] = y;
        aos[b + 2] = z;
        aos[b + 3] = w;
    }

    let t0 = Instant::now();
    let mut soa_sum: f64 = 0.0;
    for i in 0..n {
        let d = sx[i] * 0.5 + sy[i] * 0.25 + sz[i] * 0.125 + sw[i] * 0.0625;
        soa_sum += d as f64;
    }
    let mut aos_sum: f64 = 0.0;
    for i in 0..n {
        let b = i * 4;
        let d = aos[b] * 0.5 + aos[b + 1] * 0.25 + aos[b + 2] * 0.125 + aos[b + 3] * 0.0625;
        aos_sum += d as f64;
    }
    let elapsed_ns = t0.elapsed().as_nanos() as u64;

    let check = ((soa_sum + aos_sum) * 16.0) as i64;
    println!("{}", elapsed_ns);
    println!("{}", check);
}

/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Rust std::thread counterpart to bench/vex/discrete/DiscreteSaxpyBench.vex (1M SAXPY).
 */

use std::thread;
use std::time::Instant;

fn main() {
    let n: usize = 1_000_000;
    let workers: usize = 4;
    let mut x = vec![0.0f32; n];
    let mut y = vec![0.0f32; n];
    for i in 0..n {
        x[i] = ((i & 255) as f32) * 0.0625;
        y[i] = (((i * 3 + 5) & 255) as f32) * 0.125;
    }

    let t0 = Instant::now();
    let chunk = n / workers;
    let alpha: f32 = 2.5;
    thread::scope(|s| {
        let mut y_rest = y.as_mut_slice();
        for w in 0..workers {
            let start = w * chunk;
            let len = if w + 1 == workers { n - start } else { chunk };
            let (y_slice, next) = y_rest.split_at_mut(len);
            y_rest = next;
            let x_slice = &x[start..start + len];
            s.spawn(move || {
                for i in 0..len {
                    y_slice[i] = alpha * x_slice[i] + y_slice[i];
                }
            });
        }
    });
    let elapsed_ns = t0.elapsed().as_nanos() as u64;

    let mut checksum: i64 = 0;
    for &v in &y {
        checksum += (v * 32.0) as i64;
    }

    println!("{}", elapsed_ns);
    println!("{}", checksum);
}

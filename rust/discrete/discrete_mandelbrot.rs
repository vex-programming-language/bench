/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Rust std::thread counterpart to bench/vex/discrete/DiscreteMandelbrotBench.vex (1M pixels).
 */

use std::thread;
use std::time::Instant;

fn main() {
    let width: usize = 1000;
    let count: usize = width * width;
    let workers: usize = 4;
    let mut out = vec![0u32; count];

    let t0 = Instant::now();
    let chunk = count / workers;
    thread::scope(|s| {
        let mut out_rest = out.as_mut_slice();
        for w in 0..workers {
            let start = w * chunk;
            let len = if w + 1 == workers { count - start } else { chunk };
            let (out_slice, next) = out_rest.split_at_mut(len);
            out_rest = next;
            s.spawn(move || {
                for local in 0..len {
                    let gid = start + local;
                    let px = gid % width;
                    let py = gid / width;
                    let cr = -8192i32 + (px as i32) * 12;
                    let ci = -6144i32 + (py as i32) * 12;
                    let mut zr = 0i32;
                    let mut zi = 0i32;
                    let mut iter = 0u32;
                    while iter < 64 {
                        let zr2 = (zr * zr) >> 12;
                        let zi2 = (zi * zi) >> 12;
                        if zr2 + zi2 > 16384 {
                            break;
                        }
                        let next_r = zr2 - zi2 + cr;
                        let next_i = ((zr * zi) >> 11) + ci;
                        zr = next_r;
                        zi = next_i;
                        iter += 1;
                    }
                    out_slice[local] = iter;
                }
            });
        }
    });
    let elapsed_ns = t0.elapsed().as_nanos() as u64;

    let mut checksum: u64 = 0;
    for &v in &out {
        checksum += v as u64;
    }

    println!("{}", elapsed_ns);
    println!("{}", checksum);
}

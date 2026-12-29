/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Rust std::thread counterpart to bench/vex/discrete/DiscreteBlurBench.vex (1M pixels).
 */

use std::thread;
use std::time::Instant;

fn main() {
    let width: usize = 1000;
    let count: usize = width * width;
    let workers: usize = 4;
    let mut src = vec![0.0f32; count];
    let mut dst = vec![0.0f32; count];
    for i in 0..count {
        src[i] = (((i * 19 + 3) & 255) as f32) * 0.00390625;
    }

    let t0 = Instant::now();
    let chunk = count / workers;
    thread::scope(|s| {
        let src_ref = src.as_slice();
        let mut dst_rest = dst.as_mut_slice();
        for w in 0..workers {
            let start = w * chunk;
            let len = if w + 1 == workers { count - start } else { chunk };
            let (dst_slice, next) = dst_rest.split_at_mut(len);
            dst_rest = next;
            s.spawn(move || {
                for local in 0..len {
                    let gid = start + local;
                    let x = gid % width;
                    let y = gid / width;
                    if x == 0 || y == 0 || x + 1 >= width || y + 1 >= width {
                        dst_slice[local] = src_ref[gid];
                    } else {
                        let up = gid - width;
                        let dn = gid + width;
                        let sum = src_ref[up - 1] + src_ref[up] + src_ref[up + 1]
                            + src_ref[gid - 1] + src_ref[gid] + src_ref[gid + 1]
                            + src_ref[dn - 1] + src_ref[dn] + src_ref[dn + 1];
                        dst_slice[local] = sum * 0.125f32;
                    }
                }
            });
        }
    });
    let elapsed_ns = t0.elapsed().as_nanos() as u64;

    let mut checksum: i64 = 0;
    for &v in &dst {
        checksum += (v * 1000.0) as i64;
    }

    println!("{}", elapsed_ns);
    println!("{}", checksum);
}

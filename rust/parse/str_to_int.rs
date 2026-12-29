/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Rust counterpart to bench/vex/parse/StrToIntBench.vex (1M ASCII -> u64).
 */

use std::time::Instant;

fn main() {
    let entries: usize = 1000;
    let stride: usize = 10;
    let buf_len = entries * stride;
    let mut buf = vec![0u8; buf_len];

    for e in 0..entries {
        let base = e * stride;
        for d in 0..stride {
            buf[base + d] = (48 + ((e * 7 + d * 3 + 1) % 10)) as u8;
        }
    }

    let t0 = Instant::now();
    let mut acc: u64 = 0;
    for pass in 0..1000u64 {
        for e in 0..entries {
            let base = e * stride;
            let mut val: u64 = 0;
            for d in 0..stride {
                val = val * 10 + (buf[base + d] - 48) as u64;
            }
            acc = acc.wrapping_add(val ^ pass);
        }
    }
    let elapsed_ns = t0.elapsed().as_nanos() as u64;

    println!("{}", elapsed_ns);
    println!("{}", acc);
}

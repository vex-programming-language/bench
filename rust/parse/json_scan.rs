/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Rust counterpart to bench/vex/parse/JsonScanBench.vex (1M JSON bytes).
 */

use std::time::Instant;

fn main() {
    let n: usize = 1_000_000;
    let mut buf = vec![0u8; n];
    let tile = b"{\"id\":1234,\"v\":\"abcd\"}, \n";
    let mut p = 0;
    while p + 25 <= n {
        buf[p..p + 25].copy_from_slice(tile);
        p += 25;
    }

    let t0 = Instant::now();
    let mut tokens: u64 = 0;
    let mut str_bytes: u64 = 0;
    let mut num_sum: u64 = 0;
    let mut i: usize = 0;
    while i < n {
        let c = buf[i];
        if c == 34 {
            tokens += 1;
            i += 1;
            while i < n && buf[i] != 34 {
                str_bytes += buf[i] as u64;
                i += 1;
            }
            if i < n {
                i += 1;
            }
        } else if c >= 48 && c <= 57 {
            tokens += 1;
            let mut val: u64 = 0;
            while i < n && buf[i] >= 48 && buf[i] <= 57 {
                val = val * 10 + (buf[i] - 48) as u64;
                i += 1;
            }
            num_sum = num_sum.wrapping_add(val);
        } else if c == 123 || c == 125 || c == 58 || c == 44 {
            tokens += 1;
            i += 1;
        } else {
            i += 1;
        }
    }
    let elapsed_ns = t0.elapsed().as_nanos() as u64;

    let check = num_sum ^ (tokens.wrapping_mul(257)) ^ str_bytes;
    println!("{}", elapsed_ns);
    println!("{}", check);
}

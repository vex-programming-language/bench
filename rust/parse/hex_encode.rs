/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Rust counterpart to bench/vex/parse/HexEncodeBench.vex (1M bytes hex encode+decode).
 */

use std::time::Instant;

fn main() {
    let n: usize = 1_000_000;
    let hex_len = n * 2;
    let mut raw = vec![0u8; n];
    let mut hex = vec![0u8; hex_len];
    let mut dec = vec![0u8; n];
    let mut lut = [0u8; 16];
    let mut rev = [0u8; 256];

    for i in 0..10usize {
        lut[i] = (48 + i) as u8;
    }
    for i in 0..6usize {
        lut[10 + i] = (97 + i) as u8;
    }
    for i in 0..16usize {
        rev[lut[i] as usize] = i as u8;
    }
    for i in 0..n {
        raw[i] = ((i * 73 + 29) & 255) as u8;
    }

    let t0 = Instant::now();
    for i in 0..n {
        let b = raw[i] as usize;
        let o = i * 2;
        hex[o] = lut[(b >> 4) & 15];
        hex[o + 1] = lut[b & 15];
    }
    for i in 0..n {
        let o = i * 2;
        let hi = rev[hex[o] as usize];
        let lo = rev[hex[o + 1] as usize];
        dec[i] = (hi << 4) | lo;
    }
    let elapsed_ns = t0.elapsed().as_nanos() as u64;

    let mut acc: u64 = 0;
    for &b in &dec {
        acc = acc.wrapping_add(b as u64);
    }
    for (i, &b) in hex.iter().enumerate() {
        acc ^= (b as u64) << (i & 31);
    }

    println!("{}", elapsed_ns);
    println!("{}", acc);
}

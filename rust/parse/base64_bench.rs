/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Rust counterpart to bench/vex/parse/Base64Bench.vex (999,999B encode+decode).
 */

use std::time::Instant;

fn main() {
    let n: usize = 999_999;
    let enc_len = (n / 3) * 4;
    let mut raw = vec![0u8; n];
    let mut enc = vec![0u8; enc_len];
    let mut dec = vec![0u8; n];
    let mut lut = [0u8; 64];
    let mut rev = [0u8; 256];

    for i in 0..26usize {
        lut[i] = (65 + i) as u8;
        lut[26 + i] = (97 + i) as u8;
    }
    for i in 0..10usize {
        lut[52 + i] = (48 + i) as u8;
    }
    lut[62] = 43;
    lut[63] = 47;
    for i in 0..64usize {
        rev[lut[i] as usize] = i as u8;
    }
    for i in 0..n {
        raw[i] = ((i * 53 + 17) & 255) as u8;
    }

    let t0 = Instant::now();
    let mut r = 0;
    let mut w = 0;
    while r + 2 < n {
        let v = ((raw[r] as u32) << 16) | ((raw[r + 1] as u32) << 8) | (raw[r + 2] as u32);
        enc[w] = lut[((v >> 18) & 63) as usize];
        enc[w + 1] = lut[((v >> 12) & 63) as usize];
        enc[w + 2] = lut[((v >> 6) & 63) as usize];
        enc[w + 3] = lut[(v & 63) as usize];
        r += 3;
        w += 4;
    }
    r = 0;
    w = 0;
    while r + 3 < enc_len {
        let v = ((rev[enc[r] as usize] as u32) << 18)
            | ((rev[enc[r + 1] as usize] as u32) << 12)
            | ((rev[enc[r + 2] as usize] as u32) << 6)
            | (rev[enc[r + 3] as usize] as u32);
        dec[w] = ((v >> 16) & 255) as u8;
        dec[w + 1] = ((v >> 8) & 255) as u8;
        dec[w + 2] = (v & 255) as u8;
        r += 4;
        w += 3;
    }
    let elapsed_ns = t0.elapsed().as_nanos() as u64;

    let mut acc: u64 = 0;
    for &b in &dec {
        acc = acc.wrapping_add(b as u64);
    }
    for (i, &b) in enc.iter().enumerate() {
        acc ^= (b as u64) << (i & 31);
    }

    println!("{}", elapsed_ns);
    println!("{}", acc);
}

/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Rust counterpart to bench/vex/crypto/Crc32Bench.vex (1M bytes IEEE CRC-32).
 */

use std::time::Instant;

fn main() {
    let n: usize = 1_000_000;
    let mut buf = vec![0u8; n];
    let mut table = [0u32; 256];
    for i in 0..256 {
        let mut c = i as u32;
        for _ in 0..8 {
            c = if (c & 1) != 0 { (c >> 1) ^ 0xEDB8_8320 } else { c >> 1 };
        }
        table[i] = c;
    }
    for i in 0..n {
        buf[i] = ((i.wrapping_mul(73).wrapping_add(19)) & 255) as u8;
    }

    let t0 = Instant::now();
    let mut crc: u32 = 0xFFFF_FFFF;
    for i in 0..n {
        let idx = ((crc ^ buf[i] as u32) & 255) as usize;
        crc = table[idx] ^ (crc >> 8);
    }
    crc ^= 0xFFFF_FFFF;
    let elapsed_ns = t0.elapsed().as_nanos() as u64;

    println!("{}", elapsed_ns);
    println!("{}", crc as u64);
}

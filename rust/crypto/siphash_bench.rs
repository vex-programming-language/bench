/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Rust counterpart to bench/vex/crypto/SipHashBench.vex (1M u64 SipHash-2-4).
 */

use std::time::Instant;

fn main() {
    let n: u32 = 1_000_000;
    let k0: u64 = 0x0706_0504_0302_0100;
    let k1: u64 = 0x0F0E_0D0C_0B0A_0908;

    let t0 = Instant::now();
    let mut v0 = k0 ^ 0x736F_6D65_7073_6575;
    let mut v1 = k1 ^ 0x646F_7261_6E64_6F6D;
    let mut v2 = k0 ^ 0x6C79_6765_6E65_7261;
    let mut v3 = k1 ^ 0x7465_6462_7974_6573;

    for i in 0..n {
        let m = (i as u64)
            .wrapping_mul(0x9E37_79B9_7F4A_7C15)
            .wrapping_add(0x517C_C1B7_2722_0A95);
        v3 ^= m;
        for _ in 0..2 {
            v0 = v0.wrapping_add(v1); v1 = v1.rotate_left(13); v1 ^= v0; v0 = v0.rotate_left(32);
            v2 = v2.wrapping_add(v3); v3 = v3.rotate_left(16); v3 ^= v2;
            v0 = v0.wrapping_add(v3); v3 = v3.rotate_left(21); v3 ^= v0;
            v2 = v2.wrapping_add(v1); v1 = v1.rotate_left(17); v1 ^= v2; v2 = v2.rotate_left(32);
        }
        v0 ^= m;
    }

    v2 ^= 0xFF;
    for _ in 0..4 {
        v0 = v0.wrapping_add(v1); v1 = v1.rotate_left(13); v1 ^= v0; v0 = v0.rotate_left(32);
        v2 = v2.wrapping_add(v3); v3 = v3.rotate_left(16); v3 ^= v2;
        v0 = v0.wrapping_add(v3); v3 = v3.rotate_left(21); v3 ^= v0;
        v2 = v2.wrapping_add(v1); v1 = v1.rotate_left(17); v1 ^= v2; v2 = v2.rotate_left(32);
    }
    let tag = v0 ^ v1 ^ v2 ^ v3;
    let elapsed_ns = t0.elapsed().as_nanos() as u64;

    println!("{}", elapsed_ns);
    println!("{}", tag);
}

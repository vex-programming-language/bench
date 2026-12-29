/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Rust counterpart to bench/vex/crypto/XxHashBench.vex (1M u64 XXH64).
 */

use std::time::Instant;

fn main() {
    let n: usize = 1_000_000;
    let mut words = vec![0u64; n];
    for i in 0..n {
        words[i] = (i as u64)
            .wrapping_mul(0x9E37_79B1_85EB_CA87)
            .wrapping_add(0xC2B2_AE3D_27D4_EB4F);
    }

    let p1: u64 = 0x9E37_79B1_85EB_CA87;
    let p2: u64 = 0xC2B2_AE3D_27D4_EB4F;
    let p3: u64 = 0x1656_67B1_9E37_79F9;
    let p4: u64 = 0x85EB_CA77_C2B2_AE63;
    let seed: u64 = 0x1234_5678_9ABC_DEF0;

    let t0 = Instant::now();
    let mut v1 = seed.wrapping_add(p1).wrapping_add(p2);
    let mut v2 = seed.wrapping_add(p2);
    let mut v3 = seed;
    let mut v4 = seed.wrapping_sub(p1);

    let mut i = 0;
    while i + 3 < n {
        v1 = v1.wrapping_add(words[i].wrapping_mul(p2)).rotate_left(31).wrapping_mul(p1);
        v2 = v2.wrapping_add(words[i + 1].wrapping_mul(p2)).rotate_left(31).wrapping_mul(p1);
        v3 = v3.wrapping_add(words[i + 2].wrapping_mul(p2)).rotate_left(31).wrapping_mul(p1);
        v4 = v4.wrapping_add(words[i + 3].wrapping_mul(p2)).rotate_left(31).wrapping_mul(p1);
        i += 4;
    }

    let mut h = v1.rotate_left(1)
        .wrapping_add(v2.rotate_left(7))
        .wrapping_add(v3.rotate_left(12))
        .wrapping_add(v4.rotate_left(18));
    h = (h ^ v1.wrapping_mul(p2).rotate_left(31).wrapping_mul(p1)).wrapping_mul(p1).wrapping_add(p4);
    h = (h ^ v2.wrapping_mul(p2).rotate_left(31).wrapping_mul(p1)).wrapping_mul(p1).wrapping_add(p4);
    h = (h ^ v3.wrapping_mul(p2).rotate_left(31).wrapping_mul(p1)).wrapping_mul(p1).wrapping_add(p4);
    h = (h ^ v4.wrapping_mul(p2).rotate_left(31).wrapping_mul(p1)).wrapping_mul(p1).wrapping_add(p4);
    h = h.wrapping_add((n as u64) * 8);
    h = (h ^ (h >> 33)).wrapping_mul(p2);
    h = (h ^ (h >> 29)).wrapping_mul(p3);
    h ^= h >> 32;
    let elapsed_ns = t0.elapsed().as_nanos() as u64;

    println!("{}", elapsed_ns);
    println!("{}", h);
}

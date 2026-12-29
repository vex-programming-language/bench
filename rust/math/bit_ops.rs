/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Rust counterpart to bench/vex/math/BitOpsBench.vex (1,000,000 bit ops).
 */

use std::time::Instant;

#[inline]
fn popcnt64(x: u64) -> u64 {
    let mut v = x.wrapping_sub((x >> 1) & 0x5555555555555555);
    v = (v & 0x3333333333333333).wrapping_add((v >> 2) & 0x3333333333333333);
    v = (v.wrapping_add(v >> 4)) & 0x0F0F0F0F0F0F0F0F;
    v.wrapping_mul(0x0101010101010101) >> 56
}

#[inline]
fn bswap64(x: u64) -> u64 {
    let mut v = ((x & 0x00FF00FF00FF00FF) << 8) | ((x >> 8) & 0x00FF00FF00FF00FF);
    v = ((v & 0x0000FFFF0000FFFF) << 16) | ((v >> 16) & 0x0000FFFF0000FFFF);
    (v << 32) | (v >> 32)
}

#[inline]
fn clz64(x: u64) -> u64 {
    let mut n: u64 = 0;
    let mut v = x;
    if (v >> 32) == 0 {
        n += 32;
        v <<= 32;
    }
    if (v >> 48) == 0 {
        n += 16;
        v <<= 16;
    }
    if (v >> 56) == 0 {
        n += 8;
        v <<= 8;
    }
    if (v >> 60) == 0 {
        n += 4;
        v <<= 4;
    }
    if (v >> 62) == 0 {
        n += 2;
        v <<= 2;
    }
    if (v >> 63) == 0 {
        n += 1;
    }
    n
}

#[inline]
fn ctz64(x: u64) -> u64 {
    let lowbit = x & (0u64.wrapping_sub(x));
    popcnt64(lowbit.wrapping_sub(1))
}

fn main() {
    let t0 = Instant::now();
    let mut x: u64 = 0x9E3779B97F4A7C15;
    let mut acc: u64 = 0;
    for _ in 0..250_000u32 {
        x = x.wrapping_mul(6364136223846793005).wrapping_add(1442695040888963407);
        let nz = x | 1;
        let p = popcnt64(nz);
        let b = bswap64(nz);
        let lz = clz64(nz);
        let tz = ctz64(nz);
        acc = acc.wrapping_add(b ^ ((p << 12) + (lz << 6) + tz));
    }
    let elapsed_ns = t0.elapsed().as_nanos() as u64;

    println!("{}", elapsed_ns);
    println!("{}", acc);
}

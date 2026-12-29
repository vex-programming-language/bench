/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Rust counterpart to bench/vex/lang/SwitchDenseBench.vex (1M dense switches).
 */

use std::time::Instant;

fn main() {
    let t0 = Instant::now();
    let mut state: u64 = 0x1234_5678_9ABC_DEF1;
    let mut acc: u64 = 0;
    for i in 0..1_000_000u64 {
        state = state
            .wrapping_mul(6_364_136_223_846_793_005)
            .wrapping_add(1_442_695_040_888_963_407);
        let op = ((state >> 28) & 15) as u32;
        match op {
            0 => acc = acc.wrapping_add(3),
            1 => acc ^= 0x55,
            2 => acc = acc.wrapping_add(i),
            3 => acc = acc.wrapping_mul(3).wrapping_add(1),
            4 => acc ^= acc >> 3,
            5 => acc = acc.wrapping_add(17),
            6 => acc = acc.wrapping_sub(5),
            7 => acc ^= 0xAA,
            8 => acc = acc.wrapping_add(acc >> 5),
            9 => acc = acc.wrapping_mul(5).wrapping_add(7),
            10 => acc ^= i,
            11 => acc = acc.wrapping_add(31),
            12 => acc = acc.wrapping_sub(13),
            13 => acc ^= acc >> 7,
            14 => acc = acc.wrapping_add(61),
            _ => acc ^= 0xFF,
        }
    }
    let elapsed_ns = t0.elapsed().as_nanos() as u64;
    println!("{}", elapsed_ns);
    println!("{}", acc);
}

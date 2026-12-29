/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Rust counterpart to bench/vex/lang/SwitchSparseBench.vex (1M sparse switches).
 */

use std::time::Instant;

fn main() {
    let keys: [u32; 16] = [
        0x0011, 0x0037, 0x0105, 0x0409, 0x0813, 0x1027, 0x2041, 0x3119,
        0x4444, 0x6003, 0x7777, 0x9001, 0x0002, 0x1234, 0x5555, 0xAAAA,
    ];
    let t0 = Instant::now();
    let mut state: u64 = 0x9E37_79B9_7F4A_7C15;
    let mut acc: u64 = 0;
    for i in 0..1_000_000u64 {
        state = state
            .wrapping_mul(6_364_136_223_846_793_005)
            .wrapping_add(1_442_695_040_888_963_407);
        let k = keys[((state >> 28) & 15) as usize];
        match k {
            0x0011 => acc = acc.wrapping_add(11),
            0x0037 => acc ^= 37,
            0x0105 => acc = acc.wrapping_add(105),
            0x0409 => acc = acc.wrapping_mul(3).wrapping_add(9),
            0x0813 => acc ^= acc >> 4,
            0x1027 => acc = acc.wrapping_add(27),
            0x2041 => acc = acc.wrapping_sub(41),
            0x3119 => acc ^= 119,
            0x4444 => acc = acc.wrapping_add(i),
            0x6003 => acc = acc.wrapping_mul(5).wrapping_add(3),
            0x7777 => acc ^= i,
            0x9001 => acc = acc.wrapping_add(9001),
            _ => acc = acc.wrapping_add(1),
        }
    }
    let elapsed_ns = t0.elapsed().as_nanos() as u64;
    println!("{}", elapsed_ns);
    println!("{}", acc);
}

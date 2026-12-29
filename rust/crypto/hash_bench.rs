/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Rust counterpart to bench/vex/crypto/HashBench.vex (1,000,000 ChaCha20 QR).
 */

use std::hint::black_box;
use std::time::Instant;

#[inline(never)]
fn run_arx(rounds: u32) -> u64 {
    let mut a: u32 = 1634760805;
    let mut b: u32 = 857760878;
    let mut c: u32 = 2036477234;
    let mut d: u32 = 1797285236;

    for i in 0..rounds {
        a = a.wrapping_add(b);
        d = (d ^ a).rotate_left(16);
        c = c.wrapping_add(d);
        b = (b ^ c).rotate_left(12);
        a = a.wrapping_add(b);
        d = (d ^ a).rotate_left(8);
        c = c.wrapping_add(d);
        b = (b ^ c).rotate_left(7);
        a ^= i;
    }
    (((a ^ b) as u64) << 32) | ((c ^ d) as u64)
}

fn main() {
    let rounds = black_box(1_000_000u32);
    let t0 = Instant::now();
    let check = run_arx(rounds);
    let elapsed_ns = t0.elapsed().as_nanos() as u64;

    println!("{}", elapsed_ns);
    println!("{}", check);
}

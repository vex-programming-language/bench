/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Rust counterpart to bench/vex/string/StringScanBench.vex (1,000,000 bytes).
 */

use std::hint::black_box;
use std::time::Instant;

#[inline(never)]
fn scan_text(text: &[u8]) -> u64 {
    let mut hash: u64 = 14695981039346656037;
    let mut words: u64 = 0;
    let mut in_word = false;
    for &b in text {
        let mut ch = b as u32;
        if ch == 32 || ch == 10 {
            in_word = false;
        } else {
            if !in_word {
                words += 1;
                in_word = true;
            }
            if ch >= 65 && ch <= 90 {
                ch += 32;
            }
            hash = (hash ^ (ch as u64)).wrapping_mul(1099511628211);
        }
    }
    hash ^ words
}

fn main() {
    let n: usize = 1_000_000;
    let mut text = vec![0u8; n];
    for i in 0..n {
        let m = i % 11;
        if m == 10 {
            text[i] = 32;
        } else if m == 0 {
            text[i] = (65 + (i % 26)) as u8;
        } else {
            text[i] = (97 + ((i * 7) % 26)) as u8;
        }
    }

    let t0 = Instant::now();
    let check = scan_text(black_box(&text));
    let elapsed_ns = t0.elapsed().as_nanos() as u64;

    println!("{}", elapsed_ns);
    println!("{}", check);
}

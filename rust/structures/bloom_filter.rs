/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Rust counterpart to bench/vex/structures/BloomFilterBench.vex (1M ops).
 */

use std::time::Instant;

fn main() {
    let words: usize = 16_384;
    let inserts: u32 = 250_000;
    let queries: u32 = 750_000;
    let mut bits = vec![0u64; words];

    let t0 = Instant::now();
    for i in 0..inserts {
        let k = (i as u64).wrapping_mul(2_654_435_761).wrapping_add(17);
        let h1 = (k ^ (k >> 30)).wrapping_mul(0xBF58_476D_1CE4_E5B9);
        let h2 = (h1 ^ (h1 >> 27)).wrapping_mul(0x94D0_49BB_1331_11EB);
        let h3 = h2 ^ (h2 >> 31);
        bits[((h1 >> 6) & 16383) as usize] |= 1u64 << (h1 & 63);
        bits[((h2 >> 6) & 16383) as usize] |= 1u64 << (h2 & 63);
        bits[((h3 >> 6) & 16383) as usize] |= 1u64 << (h3 & 63);
    }

    let mut positives: u64 = 0;
    for i in 0..queries {
        let k = ((i & 524_287) as u64)
            .wrapping_mul(2_654_435_761)
            .wrapping_add(17);
        let h1 = (k ^ (k >> 30)).wrapping_mul(0xBF58_476D_1CE4_E5B9);
        let h2 = (h1 ^ (h1 >> 27)).wrapping_mul(0x94D0_49BB_1331_11EB);
        let h3 = h2 ^ (h2 >> 31);
        let m1 = (bits[((h1 >> 6) & 16383) as usize] >> (h1 & 63)) & 1;
        let m2 = (bits[((h2 >> 6) & 16383) as usize] >> (h2 & 63)) & 1;
        let m3 = (bits[((h3 >> 6) & 16383) as usize] >> (h3 & 63)) & 1;
        if (m1 & m2 & m3) == 1 {
            positives += 1;
        }
    }
    let elapsed_ns = t0.elapsed().as_nanos() as u64;

    let mut word_xor: u64 = 0;
    for i in 0..words {
        word_xor ^= bits[i];
    }
    let check = word_xor ^ positives.wrapping_mul(1_000_003);

    println!("{}", elapsed_ns);
    println!("{}", check);
}

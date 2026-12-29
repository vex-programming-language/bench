/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Rust counterpart to bench/vex/string/Utf8DecodeBench.vex (1M UTF-8 bytes).
 */

use std::time::Instant;

fn main() {
    let n: usize = 1_000_000;
    let mut buf = vec![0u8; n];
    let mut p = 0;
    while p + 10 <= n {
        buf[p] = 65;
        buf[p + 1] = 0xC3;
        buf[p + 2] = 0xA9;
        buf[p + 3] = 0xE2;
        buf[p + 4] = 0x82;
        buf[p + 5] = 0xAC;
        buf[p + 6] = 0xF0;
        buf[p + 7] = 0x9F;
        buf[p + 8] = 0x98;
        buf[p + 9] = 0x80;
        p += 10;
    }

    let t0 = Instant::now();
    let mut cp_sum: u64 = 0;
    let mut count: u64 = 0;
    let mut i: usize = 0;
    while i < n {
        let b0 = buf[i] as u64;
        if b0 < 0x80 {
            cp_sum = cp_sum.wrapping_add(b0);
            i += 1;
        } else if (b0 & 0xE0) == 0xC0 && i + 1 < n {
            let cp = ((b0 & 0x1F) << 6) | ((buf[i + 1] as u64) & 0x3F);
            cp_sum = cp_sum.wrapping_add(cp);
            i += 2;
        } else if (b0 & 0xF0) == 0xE0 && i + 2 < n {
            let cp = ((b0 & 0x0F) << 12)
                | (((buf[i + 1] as u64) & 0x3F) << 6)
                | ((buf[i + 2] as u64) & 0x3F);
            cp_sum = cp_sum.wrapping_add(cp);
            i += 3;
        } else if (b0 & 0xF8) == 0xF0 && i + 3 < n {
            let cp = ((b0 & 0x07) << 18)
                | (((buf[i + 1] as u64) & 0x3F) << 12)
                | (((buf[i + 2] as u64) & 0x3F) << 6)
                | ((buf[i + 3] as u64) & 0x3F);
            cp_sum = cp_sum.wrapping_add(cp);
            i += 4;
        } else {
            i += 1;
        }
        count += 1;
    }
    let elapsed_ns = t0.elapsed().as_nanos() as u64;

    let check = cp_sum ^ (count.wrapping_mul(131));
    println!("{}", elapsed_ns);
    println!("{}", check);
}

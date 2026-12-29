/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Rust counterpart to bench/vex/parse/CsvParseBench.vex (1M CSV bytes).
 */

use std::time::Instant;

fn main() {
    let n: usize = 1_000_000;
    let mut buf = vec![0u8; n];
    let row = b"12345,6789,42,90123\n";
    let mut p = 0;
    while p + 20 <= n {
        buf[p..p + 20].copy_from_slice(row);
        p += 20;
    }

    let t0 = Instant::now();
    let mut sum: u64 = 0;
    let mut rows: u64 = 0;
    let mut field: u64 = 0;
    let mut col: u32 = 0;
    for &c in &buf {
        if c >= 48 && c <= 57 {
            field = field * 10 + (c - 48) as u64;
        } else if c == 44 {
            sum = sum.wrapping_add(field.wrapping_mul((col + 1) as u64));
            field = 0;
            col += 1;
        } else if c == 10 {
            sum = sum.wrapping_add(field.wrapping_mul((col + 1) as u64));
            field = 0;
            col = 0;
            rows += 1;
        }
    }
    let elapsed_ns = t0.elapsed().as_nanos() as u64;

    let check = sum ^ (rows.wrapping_mul(17));
    println!("{}", elapsed_ns);
    println!("{}", check);
}

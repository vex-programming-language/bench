/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Rust head-to-head counterpart to bench/vex/string/GrepScanBench.vex.
 */

use std::time::Instant;

fn grep_pass(buf: &[u8], needle: &[u8]) -> u64 {
    let n = buf.len();
    let m = needle.len();
    if m == 0 || n < m {
        return 0;
    }
    let first = needle[0];
    let last = needle[m - 1];
    let mut line_num: u64 = 1;
    let mut line_start: usize = 0;
    let mut acc: u64 = 0;
    let mut i: usize = 0;
    while i < n {
        let mut end = i;
        while end < n && buf[end] != 10 {
            end += 1;
        }
        if end >= line_start + m {
            let lim = end - m + 1;
            let mut p = line_start;
            while p < lim {
                if buf[p] == first && buf[p + m - 1] == last {
                    let mut eq = true;
                    for k in 1..(m - 1) {
                        if buf[p + k] != needle[k] {
                            eq = false;
                            break;
                        }
                    }
                    if eq {
                        let col = p - line_start;
                        let mut code: u64 = 0;
                        if p + m + 3 < end {
                            code = ((buf[p + m] as u64) << 24)
                                | ((buf[p + m + 1] as u64) << 16)
                                | ((buf[p + m + 2] as u64) << 8)
                                | (buf[p + m + 3] as u64);
                        }
                        acc = acc
                            .wrapping_add(line_num.wrapping_mul(31))
                            .wrapping_add(col as u64)
                            .wrapping_add(code);
                        break;
                    }
                }
                p += 1;
            }
        }
        line_num += 1;
        i = end + 1;
        line_start = i;
    }
    acc
}

fn main() {
    let lines: usize = 32768;
    let line_len: usize = 64;
    let total = lines * line_len;
    let mut buf = vec![0u8; total];
    let needle: [u8; 11] = [69, 82, 82, 79, 82, 95, 67, 79, 68, 69, 58];

    for ln in 0..lines {
        let base = ln * line_len;
        for c in 0..(line_len - 1) {
            buf[base + c] = (97 + ((ln + c * 7) % 26)) as u8;
        }
        buf[base + line_len - 1] = 10;
        let pos = base + 12 + (ln & 15);
        if ln % 17 == 0 {
            buf[pos..pos + 11].copy_from_slice(&needle);
            buf[pos + 11] = (48 + ((ln / 17) % 10)) as u8;
            buf[pos + 12] = (48 + ((ln / 170) % 10)) as u8;
            buf[pos + 13] = (48 + ((ln / 1700) % 10)) as u8;
            buf[pos + 14] = (48 + (ln & 7)) as u8;
        } else if ln % 17 == 5 {
            buf[pos..pos + 11].copy_from_slice(&needle);
            buf[pos + 9] = 88;
        }
    }

    let t0 = Instant::now();
    let mut acc: u64 = 0;
    for pass in 0..4u64 {
        acc ^= grep_pass(&buf, &needle).wrapping_add(pass.wrapping_mul(17));
    }
    let elapsed_ns = t0.elapsed().as_nanos() as u64;

    println!("{}", elapsed_ns);
    println!("{}", acc);
}

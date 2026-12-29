/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Rust counterpart to bench/vex/parse/RegexMatchBench.vex (1M bytes DFA scan).
 */

use std::time::Instant;

fn main() {
    let n: usize = 1_000_000;
    let mut buf = vec![0u8; n];
    let tile = b"foo_1 = 429 + bar2;\n";
    let mut p = 0;
    while p + 20 <= n {
        buf[p..p + 20].copy_from_slice(tile);
        p += 20;
    }

    let t0 = Instant::now();
    let mut state: u32 = 0;
    let mut idents: u64 = 0;
    let mut nums: u64 = 0;
    let mut span_sum: u64 = 0;
    let mut cur_len: u64 = 0;
    for &c in &buf {
        let is_alpha = (c >= 65 && c <= 90) || (c >= 97 && c <= 122) || c == 95;
        let is_digit = c >= 48 && c <= 57;
        match state {
            0 => {
                if is_alpha {
                    state = 1;
                    cur_len = 1;
                } else if is_digit {
                    state = 2;
                    cur_len = 1;
                }
            }
            1 => {
                if is_alpha || is_digit {
                    cur_len += 1;
                } else {
                    idents += 1;
                    span_sum += cur_len;
                    cur_len = 0;
                    state = 0;
                }
            }
            2 => {
                if is_digit {
                    cur_len += 1;
                } else {
                    nums += 1;
                    span_sum += cur_len;
                    cur_len = 0;
                    if is_alpha {
                        state = 1;
                        cur_len = 1;
                    } else {
                        state = 0;
                    }
                }
            }
            _ => state = 0,
        }
    }
    if state == 1 {
        idents += 1;
        span_sum += cur_len;
    } else if state == 2 {
        nums += 1;
        span_sum += cur_len;
    }
    let elapsed_ns = t0.elapsed().as_nanos() as u64;

    let check = (idents.wrapping_mul(10007)) ^ (nums.wrapping_mul(257)) ^ span_sum;
    println!("{}", elapsed_ns);
    println!("{}", check);
}

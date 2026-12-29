/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Rust counterpart to bench/vex/crypto/AesRoundBench.vex (1M bytes AES-128).
 */

use std::time::Instant;

#[inline(always)]
fn xtime(a: u32) -> u32 {
    let hi = (a >> 7) & 1;
    ((a << 1) ^ (hi * 0x1B)) & 255
}

#[inline(always)]
fn rotl8(x: u32, r: u32) -> u32 {
    ((x << r) | (x >> (8 - r))) & 255
}

fn main() {
    let blocks: u32 = 62_500;
    let mut sbox = [0u8; 256];
    let mut st = [0u8; 16];
    let mut tmp = [0u8; 16];
    let mut rk = [0u8; 16];

    sbox[0] = 0x63;
    let mut p: u32 = 1;
    let mut q: u32 = 1;
    for _ in 0..255 {
        p = (p ^ xtime(p)) & 255;
        q = (q ^ (q << 1)) & 255;
        q = (q ^ (q << 2)) & 255;
        q = (q ^ (q << 4)) & 255;
        if (q & 0x80) != 0 { q = (q ^ 0x09) & 255; }
        let xf = q ^ rotl8(q, 1) ^ rotl8(q, 2) ^ rotl8(q, 3) ^ rotl8(q, 4);
        sbox[(p & 255) as usize] = ((xf ^ 0x63) & 255) as u8;
    }
    for i in 0..16 {
        st[i] = ((i * 17 + 3) & 255) as u8;
        rk[i] = ((i * 29 + 11) & 255) as u8;
    }

    let t0 = Instant::now();
    for blk in 0..blocks {
        st[0] ^= (blk & 255) as u8;
        for rnd in 0..10u32 {
            for i in 0..16 {
                tmp[i] = sbox[st[i] as usize];
            }
            st[0] = tmp[0]; st[1] = tmp[5]; st[2] = tmp[10]; st[3] = tmp[15];
            st[4] = tmp[4]; st[5] = tmp[9]; st[6] = tmp[14]; st[7] = tmp[3];
            st[8] = tmp[8]; st[9] = tmp[13]; st[10] = tmp[2]; st[11] = tmp[7];
            st[12] = tmp[12]; st[13] = tmp[1]; st[14] = tmp[6]; st[15] = tmp[11];

            if rnd < 9 {
                for col in 0..4 {
                    let c = col * 4;
                    let a0 = st[c] as u32;
                    let a1 = st[c + 1] as u32;
                    let a2 = st[c + 2] as u32;
                    let a3 = st[c + 3] as u32;
                    let t = a0 ^ a1 ^ a2 ^ a3;
                    st[c] = ((a0 ^ t ^ xtime(a0 ^ a1)) & 255) as u8;
                    st[c + 1] = ((a1 ^ t ^ xtime(a1 ^ a2)) & 255) as u8;
                    st[c + 2] = ((a2 ^ t ^ xtime(a2 ^ a3)) & 255) as u8;
                    st[c + 3] = ((a3 ^ t ^ xtime(a3 ^ a0)) & 255) as u8;
                }
            }
            for i in 0..16 {
                st[i] = ((st[i] as u32 ^ rk[i] as u32 ^ rnd) & 255) as u8;
            }
        }
    }
    let elapsed_ns = t0.elapsed().as_nanos() as u64;

    let mut check: u64 = 0;
    for i in 0..16 {
        check = check.wrapping_mul(257) ^ (st[i] as u64);
    }
    println!("{}", elapsed_ns);
    println!("{}", check);
}

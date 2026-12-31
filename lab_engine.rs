// Fixed-layout WebAssembly adapter for a 64 -> 512 ReLU -> 10 classifier.
static mut W: [f32; 512 * 75] = [0.; 512 * 75];
static mut C: [f32; 10] = [0.; 10];
static mut CENTERS: [f32; 32 * 64] = [0.; 32 * 64];
static mut ORDER: [u16; 32 * 512] = [0; 32 * 512];
static mut INPUT: [f32; 5000 * 64] = [0.; 5000 * 64];
#[no_mangle]
pub fn ptr(i: usize) -> usize {
    match i {
        0 => (&raw mut W) as usize,
        1 => (&raw mut C) as usize,
        2 => (&raw mut CENTERS) as usize,
        3 => (&raw mut ORDER) as usize,
        _ => (&raw mut INPUT) as usize,
    }
}
#[no_mangle]
pub unsafe fn run(i: usize, n: usize) -> usize {
    assert!(i < 5000 && n <= 512);
    let mut group = 0;
    if n < 512 {
        let mut best = f32::INFINITY;
        for g in 0..32 {
            let mut dist = 0.;
            for j in 0..64 {
                let d = INPUT[64 * i + j] - CENTERS[g * 64 + j];
                dist += d * d;
            }
            if dist < best {
                group = g;
                best = dist
            }
        }
    }
    let mut scores = C;
    for r in 0..n {
        let h = if n == 512 {
            r
        } else {
            ORDER[group * 512 + r] as usize
        };
        let mut z = W[h * 75 + 64];
        for j in 0..64 {
            z += INPUT[64 * i + j] * W[h * 75 + j]
        }
        if z > 0. {
            for j in 0..10 {
                scores[j] += W[h * 75 + 65 + j] * z
            }
        }
    }
    let mut win = 0;
    for j in 1..10 {
        if scores[j] > scores[win] {
            win = j
        }
    }
    group * 10 + win
}

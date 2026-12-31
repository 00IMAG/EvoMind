#![cfg_attr(target_os = "android", no_std)]
#[cfg(target_os = "android")]
#[panic_handler]
fn panic(_: &core::panic::PanicInfo) -> ! {
    loop {
        core::hint::spin_loop()
    }
}
const N: usize = 4096;
type Vector = [u8; N];
fn features(s: &str, v: &mut Vector) {
    v.fill(0);
    for word in s.split(' ').filter(|w| !w.is_empty()) {
        let mut h = 13u32;
        let (mut a, mut b) = (1u32, 2u32);
        for c in word.chars().map(|c| c as u32).chain(core::iter::once(3)) {
            h = h.wrapping_mul(16777619) ^ c;
            let t = (a.wrapping_mul(397) ^ b).wrapping_mul(313) ^ c;
            v[t as usize % (N / 2)] = 1;
            a = b;
            b = c;
        }
        v[N / 2 + h as usize % (N / 2)] = 2;
    }
}
fn norm(x: &Vector) -> u32 {
    x.iter().map(|&i| u32::from(i).pow(2)).sum()
}
fn similarity(x: &Vector, n: u32, y: &Vector) -> i32 {
    let mut dot = 0u32;
    let mut m = 0u32;
    for (&i, &j) in x.iter().zip(y) {
        dot += u32::from(i * j);
        m += u32::from(j * j)
    }
    if m * n == 0 {
        return 0;
    }
    (10000u64 * dot as u64 * dot as u64 / (m * n) as u64) as i32
}
// Incremental nearest-example classifier. Each row adds one labeled support point.
// Return the index, or abstain when competing labels have very close scores.
fn predict(data: &str) -> i32 {
    let mut rows = data.lines();
    let q = rows.next().unwrap_or("");
    if q.is_empty() {
        return -1;
    }
    let mut x = [0; N];
    features(q, &mut x);
    let n = norm(&x);
    let mut y = [0; N];
    let (mut best, mut next, mut label, mut id) = (0, 0, "", -1);
    for (i, row) in rows.enumerate() {
        let Some((s, l)) = row.split_once('\t') else {
            return -1;
        };
        if s == q {
            return i as i32;
        }
        features(s, &mut y);
        let score = similarity(&x, n, &y);
        if score > best {
            if label != l {
                next = best
            }
            best = score;
            label = l;
            id = i as i32
        } else if label != l {
            next = next.max(score)
        }
    }
    if best >= 4356 && best - next >= 800 {
        id
    } else {
        -1
    }
}
#[cfg(target_os = "android")]
#[no_mangle]
pub unsafe extern "system" fn Java_ma_evomind_seed_Main_predict(
    env: *const *const usize,
    _class: usize,
    buf: usize,
) -> i32 {
    type Env = *const *const usize;
    let addr: unsafe extern "system" fn(Env, usize) -> *const u8 =
        core::mem::transmute(*(*env).add(230));
    let cap: unsafe extern "system" fn(Env, usize) -> i64 = core::mem::transmute(*(*env).add(231));
    let p = addr(env, buf);
    let len = cap(env, buf);
    if p.is_null() || len <= 0 || len > 16_000_000 {
        return -1;
    }
    core::str::from_utf8(core::slice::from_raw_parts(p, len as usize))
        .map(predict)
        .unwrap_or(-1)
}
#[test]
fn exact() {
    assert_eq!(predict("سميتي\nسميتي\t1"), 0)
}
#[test]
fn similar() {
    assert_eq!(
        predict("what is my project called\nwhat is my project\t1"),
        0
    )
}
#[test]
fn unknown() {
    assert_eq!(predict("orange\nmy name\t1"), -1)
}
#[test]
fn ambiguity() {
    assert_eq!(
        predict("my favorite thing\nmy favorite thing a\t1\nmy favorite thing b\t2"),
        -1
    )
}
#[test]
fn more() {
    assert_eq!(
        predict("my favorite thing\nmy favorite thing a\t1\nmy favorite thing b\t1"),
        0
    )
}
#[cfg(target_os = "android")]
mod runtime {
    #[no_mangle]
    pub extern "C" fn rust_eh_personality() {}
    #[no_mangle]
    pub unsafe extern "C" fn memset(p: *mut u8, c: i32, n: usize) -> *mut u8 {
        for i in 0..n {
            p.add(i).write_volatile(c as u8)
        }
        p
    }
    #[no_mangle]
    pub unsafe extern "C" fn memcmp(p: *const u8, q: *const u8, n: usize) -> i32 {
        for i in 0..n {
            let d = p.add(i).read_volatile() as i32 - q.add(i).read_volatile() as i32;
            if d != 0 {
                return d;
            }
        }
        0
    }
}

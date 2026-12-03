//! High-precision biquad filter coefficients and 10-band / 13x9 2D Tone Matrix gain-curve solver.

use std::f64::consts::PI;

#[derive(Debug, Clone, uniffi::Record)]
pub struct BiquadCoeffs {
    pub b0: f64,
    pub b1: f64,
    pub b2: f64,
    pub a1: f64,
    pub a2: f64,
}

/// Computes RBJ peaking EQ biquad coefficients for a band frequency, gain (dB), Q, and sample rate.
#[uniffi::export]
pub fn compute_peaking_biquad(
    freq_hz: f64,
    gain_db: f64,
    q: f64,
    sample_rate_hz: f64,
) -> BiquadCoeffs {
    let a = 10f64.powf(gain_db / 40.0);
    let w0 = 2.0 * PI * (freq_hz.clamp(20.0, sample_rate_hz * 0.45) / sample_rate_hz.max(8000.0));
    let cos_w0 = w0.cos();
    let alpha = w0.sin() / (2.0 * q.max(0.1));

    let b0 = 1.0 + alpha * a;
    let b1 = -2.0 * cos_w0;
    let b2 = 1.0 - alpha * a;
    let a0 = 1.0 + alpha / a;
    let a1 = -2.0 * cos_w0;
    let a2 = 1.0 - alpha / a;

    BiquadCoeffs {
        b0: b0 / a0,
        b1: b1 / a0,
        b2: b2 / a0,
        a1: a1 / a0,
        a2: a2 / a0,
    }
}

/// Solves a smooth 10-band EQ curve (-12 dB .. +12 dB) from normalized 2D Tone Matrix coordinates:
/// norm_x in [-1..1] tilts Warm/Bass (-) <-> Bright/Treble (+)
/// norm_y in [-1..1] shapes Intimate/Vocal (-) <-> Dynamic/V-Shape (+)
#[uniffi::export]
pub fn solve_10_band_tone_curve(norm_x: f32, norm_y: f32) -> Vec<f32> {
    let x = norm_x.clamp(-1.0, 1.0);
    let y = norm_y.clamp(-1.0, 1.0);
    let band_positions: [f32; 10] = [
        -1.0, -0.78, -0.56, -0.33, -0.11, 0.11, 0.33, 0.56, 0.78, 1.0,
    ];
    band_positions
        .iter()
        .map(|&p| {
            let tilt = x * p * 6.0;
            let v_curve = y * ((p * p) * 7.5 - 3.0);
            (tilt + v_curve).clamp(-12.0, 12.0)
        })
        .collect()
}

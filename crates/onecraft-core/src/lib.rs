//! OneCraft Native Rust Core Engine
//! Copyright (C) 2025-2026 Tanmay Datta — Licensed under GNU GPL-3.0.

pub mod dsp_matrix;
pub mod format_planner;
pub mod lyrics_engine;
pub mod media_index;
pub mod studio_engine;

uniffi::setup_scaffolding!();

#[uniffi::export]
pub fn core_version() -> String {
    format!("onecraft-core v{} (Rust)", env!("CARGO_PKG_VERSION"))
}

// --- Direct JNI bridge for zero-overhead Kotlin interop ---
#[cfg(target_os = "android")]
pub mod android_jni {
    use jni::objects::{JByteArray, JClass, JString};
    use jni::sys::{jboolean, jdouble, jfloatArray, jlong, jstring};
    use jni::JNIEnv;

    #[no_mangle]
    pub extern "system" fn Java_com_tanmaydatta_onecraft_nativecore_OneCraftCoreBridge_nativeCoreVersion<'a>(
        env: JNIEnv<'a>,
        _class: JClass<'a>,
    ) -> jstring {
        env.new_string(crate::core_version())
            .map(|s| s.into_raw())
            .unwrap_or(std::ptr::null_mut())
    }

    #[no_mangle]
    pub extern "system" fn Java_com_tanmaydatta_onecraft_nativecore_OneCraftCoreBridge_nativeValidateMediaMagic<'a>(
        env: JNIEnv<'a>,
        _class: JClass<'a>,
        file_name: JString<'a>,
        header: JByteArray<'a>,
        size_bytes: jlong,
        duration_ms: jlong,
    ) -> jboolean {
        let name: String = env.get_string(&file_name).map(Into::into).unwrap_or_default();
        let bytes = env.convert_byte_array(header).unwrap_or_default();
        let ok = crate::media_index::validate_media_candidate(
            &name,
            &bytes,
            size_bytes.max(0) as u64,
            duration_ms.max(0) as u64,
        );
        if ok { 1 } else { 0 }
    }

    #[no_mangle]
    pub extern "system" fn Java_com_tanmaydatta_onecraft_nativecore_OneCraftCoreBridge_nativeSolveToneMatrix<'a>(
        env: JNIEnv<'a>,
        _class: JClass<'a>,
        norm_x: f32,
        norm_y: f32,
    ) -> jfloatArray {
        let bands = crate::dsp_matrix::solve_10_band_tone_curve(norm_x, norm_y);
        env.new_float_array(bands.len() as i32)
            .and_then(|arr| {
                env.set_float_array_region(&arr, 0, &bands)?;
                Ok(arr.into_raw())
            })
            .unwrap_or(std::ptr::null_mut())
    }

    #[no_mangle]
    pub extern "system" fn Java_com_tanmaydatta_onecraft_nativecore_OneCraftCoreBridge_nativeEvalFormula<'a>(
        env: JNIEnv<'a>,
        _class: JClass<'a>,
        formula: JString<'a>,
        grid_json: JString<'a>,
    ) -> jdouble {
        let expr: String = env.get_string(&formula).map(Into::into).unwrap_or_default();
        let grid: String = env.get_string(&grid_json).map(Into::into).unwrap_or_default();
        crate::studio_engine::evaluate_formula_json(&expr, &grid).unwrap_or(f64::NAN)
    }

    #[no_mangle]
    pub extern "system" fn Java_com_tanmaydatta_onecraft_nativecore_OneCraftCoreBridge_nativeSanitizeFilename<'a>(
        env: JNIEnv<'a>,
        _class: JClass<'a>,
        raw: JString<'a>,
    ) -> jstring {
        let input: String = env.get_string(&raw).map(Into::into).unwrap_or_default();
        let cleaned = crate::format_planner::sanitize_filename(&input);
        env.new_string(cleaned)
            .map(|s| s.into_raw())
            .unwrap_or(std::ptr::null_mut())
    }
}

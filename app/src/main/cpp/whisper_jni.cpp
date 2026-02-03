#include <jni.h>
#include <string>
#include <vector>
#include <fstream>
#include <sstream>
#include <cstdint>

#include "whisper.h"

// ---------- WAV reader ----------
static bool read_wav_16bit_pcm(
        const char* path,
        std::vector<float>& out_pcm,
        int& out_sr
) {
    std::ifstream f(path, std::ios::binary);
    if (!f.is_open()) return false;

    char riff[4]; f.read(riff, 4);
    if (std::string(riff, 4) != "RIFF") return false;

    f.ignore(4); // size
    char wave[4]; f.read(wave, 4);
    if (std::string(wave, 4) != "WAVE") return false;

    uint16_t audio_format = 0, channels = 0, bits = 0;
    uint32_t sample_rate = 0;
    std::vector<char> data;

    while (f.good()) {
        char id[4]; f.read(id, 4);
        uint32_t size = 0; f.read((char*)&size, 4);

        if (std::string(id, 4) == "fmt ") {
            f.read((char*)&audio_format, 2);
            f.read((char*)&channels, 2);
            f.read((char*)&sample_rate, 4);
            f.ignore(6);
            f.read((char*)&bits, 2);
            f.ignore(size - 16);
        } else if (std::string(id, 4) == "data") {
            data.resize(size);
            f.read(data.data(), size);
            break;
        } else {
            f.ignore(size);
        }
    }

    if (audio_format != 1 || bits != 16 || data.empty()) return false;

    out_sr = sample_rate;
    const int16_t* samples = (const int16_t*)data.data();
    size_t count = data.size() / 2;

    out_pcm.resize(count);
    for (size_t i = 0; i < count; i++) {
        out_pcm[i] = samples[i] / 32768.0f;
    }

    return true;
}

static std::string jstr(JNIEnv* env, jstring js) {
    const char* c = env->GetStringUTFChars(js, nullptr);
    std::string s(c);
    env->ReleaseStringUTFChars(js, c);
    return s;
}

extern "C"
JNIEXPORT jstring JNICALL
Java_com_example_san_whisper_WhisperEngine_transcribeWavNative(
        JNIEnv* env,
        jobject,
        jstring modelPath,
        jstring wavPath,
        jstring language
) {
    std::string model = jstr(env, modelPath);
    std::string wav   = jstr(env, wavPath);
    std::string lang  = jstr(env, language);

    std::vector<float> pcm;
    int sr = 0;

    if (!read_wav_16bit_pcm(wav.c_str(), pcm, sr)) {
        return env->NewStringUTF("ERROR: Ne mogu da procitam WAV");
    }

    if (sr != 16000) {
        return env->NewStringUTF("ERROR: WAV mora biti 16kHz");
    }

    whisper_context* ctx = whisper_init_from_file(model.c_str());
    if (!ctx) {
        return env->NewStringUTF("ERROR: Ne mogu da ucitam model");
    }

    whisper_full_params p =
            whisper_full_default_params(WHISPER_SAMPLING_GREEDY);
    p.n_threads = 2;
    p.translate = false;
    p.language = lang.c_str();

    if (whisper_full(ctx, p, pcm.data(), pcm.size()) != 0) {
        whisper_free(ctx);
        return env->NewStringUTF("ERROR: whisper_full failed");
    }

    std::ostringstream out;
    int n = whisper_full_n_segments(ctx);
    for (int i = 0; i < n; i++) {
        out << whisper_full_get_segment_text(ctx, i);
    }

    whisper_free(ctx);
    return env->NewStringUTF(out.str().c_str());
}


//#include <jni.h>
//#include <string>
//#include <vector>
//#include <fstream>
//#include <sstream>
//#include <cstdint>
//
//#include "whisper.h"
//
//// --- Minimal WAV reader (PCM 16-bit, mono/stereo) -> float32 [-1, 1] ---
//static bool read_wav_16bit_pcm(const char* path, std::vector<float>& out_pcmf, int& out_sr) {
//    std::ifstream f(path, std::ios::binary);
//    if (!f.is_open()) return false;
//
//    auto read_u32 = [&](uint32_t& v) { f.read(reinterpret_cast<char*>(&v), 4); return f.good(); };
//    auto read_u16 = [&](uint16_t& v) { f.read(reinterpret_cast<char*>(&v), 2); return f.good(); };
//
//    char riff[4];
//    f.read(riff, 4);
//    if (!f.good() || std::string(riff, 4) != "RIFF") return false;
//
//    uint32_t chunk_size = 0;
//    if (!read_u32(chunk_size)) return false;
//
//    char wave[4];
//    f.read(wave, 4);
//    if (!f.good() || std::string(wave, 4) != "WAVE") return false;
//
//    uint16_t audio_format = 0;
//    uint16_t num_channels = 0;
//    uint32_t sample_rate = 0;
//    uint16_t bits_per_sample = 0;
//
//    std::vector<char> data_bytes;
//
//    while (f.good() && !f.eof()) {
//        char chunk_id[4];
//        f.read(chunk_id, 4);
//        if (!f.good()) break;
//
//        uint32_t subchunk_size = 0;
//        if (!read_u32(subchunk_size)) break;
//
//        std::string id(chunk_id, 4);
//
//        if (id == "fmt ") {
//            if (!read_u16(audio_format)) return false;
//            if (!read_u16(num_channels)) return false;
//            if (!read_u32(sample_rate)) return false;
//
//            uint32_t byte_rate = 0; uint16_t block_align = 0;
//            if (!read_u32(byte_rate)) return false;
//            if (!read_u16(block_align)) return false;
//
//            if (!read_u16(bits_per_sample)) return false;
//
//            if (subchunk_size > 16) {
//                f.seekg(subchunk_size - 16, std::ios::cur);
//            }
//        } else if (id == "data") {
//            data_bytes.resize(subchunk_size);
//            if (subchunk_size > 0) {
//                f.read(reinterpret_cast<char*>(data_bytes.data()), subchunk_size);
//                if (!f.good()) return false;
//            }
//        } else {
//            f.seekg(subchunk_size, std::ios::cur);
//        }
//    }
//
//    if (audio_format != 1) return false;     // PCM
//    if (bits_per_sample != 16) return false; // 16-bit
//    if (sample_rate == 0) return false;
//    if (data_bytes.empty()) return false;
//
//    out_sr = (int)sample_rate;
//
//    const int16_t* samples = reinterpret_cast<const int16_t*>(data_bytes.data());
//    const size_t sample_count_total = data_bytes.size() / sizeof(int16_t);
//
//    if (num_channels == 1) {
//        out_pcmf.resize(sample_count_total);
//        for (size_t i = 0; i < sample_count_total; i++) {
//            out_pcmf[i] = (float)samples[i] / 32768.0f;
//        }
//    } else if (num_channels == 2) {
//        const size_t frames = sample_count_total / 2;
//        out_pcmf.resize(frames);
//        for (size_t i = 0; i < frames; i++) {
//            float l = (float)samples[2*i]     / 32768.0f;
//            float r = (float)samples[2*i + 1] / 32768.0f;
//            out_pcmf[i] = 0.5f * (l + r);
//        }
//    } else {
//        return false;
//    }
//
//    return true;
//}
//
//static std::string jstring_to_std(JNIEnv* env, jstring js) {
//    if (!js) return "";
//    const char* c = env->GetStringUTFChars(js, nullptr);
//    std::string s = c ? c : "";
//    env->ReleaseStringUTFChars(js, c);
//    return s;
//}
//
//extern "C"
//JNIEXPORT jstring JNICALL
//Java_com_example_san_whisper_WhisperEngine_transcribeWavNative(
//        JNIEnv* env,
//        jobject,
//        jstring modelPath,
//        jstring wavPath,
//        jstring language
//) {
//    const std::string model = jstring_to_std(env, modelPath);
//    const std::string wav   = jstring_to_std(env, wavPath);
//    const std::string lang  = jstring_to_std(env, language);
//
//    std::vector<float> pcmf32;
//    int sr = 0;
//    if (!read_wav_16bit_pcm(wav.c_str(), pcmf32, sr)) {
//        std::string err = "ERROR: Ne mogu da procitam WAV (mora PCM 16-bit mono/stereo): " + wav;
//        return env->NewStringUTF(err.c_str());
//    }
//
//    if (sr != 16000) {
//        std::string err = "ERROR: WAV sample rate je " + std::to_string(sr) +
//                          ". Snimaj/konvertuj na 16000Hz (16k) za whisper.";
//        return env->NewStringUTF(err.c_str());
//    }
//
//    whisper_context* ctx = whisper_init_from_file(model.c_str());
//    if (!ctx) {
//        std::string err = "ERROR: Ne mogu da ucitam model: " + model;
//        return env->NewStringUTF(err.c_str());
//    }
//
//    whisper_full_params params = whisper_full_default_params(WHISPER_SAMPLING_GREEDY);
//    params.print_progress   = false;
//    params.print_realtime   = false;
//    params.print_timestamps = false;
//    params.print_special    = false;
//
//    params.n_threads = 2;
//    params.translate = false;
//
//    if (!lang.empty()) {
//        params.language = lang.c_str();
//    }
//
//    int ret = whisper_full(ctx, params, pcmf32.data(), (int)pcmf32.size());
//    if (ret != 0) {
//        whisper_free(ctx);
//        std::string err = "ERROR: whisper_full failed (" + std::to_string(ret) + ")";
//        return env->NewStringUTF(err.c_str());
//    }
//
//    const int n_segments = whisper_full_n_segments(ctx);
//    std::ostringstream oss;
//    for (int i = 0; i < n_segments; i++) {
//        const char* text = whisper_full_get_segment_text(ctx, i);
//        if (text) oss << text;
//    }
//
//    whisper_free(ctx);
//
//    const std::string out = oss.str();
//    if (out.empty()) {
//        return env->NewStringUTF("INFO: Transkript je prazan (proveri audio / tihu snimku).");
//    }
//
//    return env->NewStringUTF(out.c_str());
//}
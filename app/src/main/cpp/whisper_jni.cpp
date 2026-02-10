#include <jni.h>
#include <string>
#include <vector>
#include <fstream>
#include <sstream>
#include <cstdint>

#include <android/log.h>

#include "whisper.h"

#define LOG_TAG "whisper_jni"
#define LOGI(...) __android_log_print(ANDROID_LOG_INFO,  LOG_TAG, __VA_ARGS__)
#define LOGE(...) __android_log_print(ANDROID_LOG_ERROR, LOG_TAG, __VA_ARGS__)

static std::string jstr(JNIEnv* env, jstring js) {
    if (!js) return "";
    const char* c = env->GetStringUTFChars(js, nullptr);
    std::string s(c ? c : "");
    env->ReleaseStringUTFChars(js, c);
    return s;
}

static bool read_wav_16bit_pcm(
        const char* path,
        std::vector<float>& out_pcm,
        int& out_sr
) {
    LOGI("Reading WAV: %s", path);

    std::ifstream f(path, std::ios::binary);
    if (!f.is_open()) {
        LOGE("Failed to open WAV file");
        return false;
    }

    char riff[4]; f.read(riff, 4);
    if (!f.good() || std::string(riff, 4) != "RIFF") {
        LOGE("Not a RIFF file");
        return false;
    }

    f.ignore(4);
    char wave[4]; f.read(wave, 4);
    if (!f.good() || std::string(wave, 4) != "WAVE") {
        LOGE("Not a WAVE file");
        return false;
    }

    uint16_t audio_format = 0;
    uint16_t channels = 0;
    uint16_t bits = 0;
    uint32_t sample_rate = 0;

    std::vector<char> data;

    while (f.good()) {
        char id[4]; f.read(id, 4);
        if (!f.good()) break;

        uint32_t size = 0; f.read(reinterpret_cast<char*>(&size), 4);
        if (!f.good()) break;

        std::string sid(id, 4);

        if (sid == "fmt ") {
            f.read(reinterpret_cast<char*>(&audio_format), 2);
            f.read(reinterpret_cast<char*>(&channels), 2);
            f.read(reinterpret_cast<char*>(&sample_rate), 4);

            f.ignore(6);

            f.read(reinterpret_cast<char*>(&bits), 2);

            if (size > 16) {
                f.ignore(size - 16);
            }

            LOGI("WAV fmt: format=%u channels=%u sr=%u bits=%u",
                 (unsigned)audio_format, (unsigned)channels, (unsigned)sample_rate, (unsigned)bits);

        } else if (sid == "data") {
            LOGI("WAV data chunk size=%u", size);
            data.resize(size);
            f.read(data.data(), size);
            break;

        } else {
            f.ignore(size);
        }

        if (size & 1) {
            f.ignore(1);
        }
    }

    if (audio_format != 1) {
        LOGE("Unsupported WAV audio_format=%u (need PCM=1)", (unsigned)audio_format);
        return false;
    }
    if (bits != 16) {
        LOGE("Unsupported WAV bits=%u (need 16)", (unsigned)bits);
        return false;
    }
    if (channels != 1 && channels != 2) {
        LOGE("Unsupported WAV channels=%u (need 1 or 2)", (unsigned)channels);
        return false;
    }
    if (data.empty()) {
        LOGE("WAV data chunk empty");
        return false;
    }

    out_sr = (int)sample_rate;

    const int16_t* samples = reinterpret_cast<const int16_t*>(data.data());
    const size_t sampleCount = data.size() / sizeof(int16_t);

    if (channels == 1) {
        out_pcm.resize(sampleCount);
        for (size_t i = 0; i < sampleCount; i++) {
            out_pcm[i] = samples[i] / 32768.0f;
        }
    } else {
        const size_t frames = sampleCount / 2;
        out_pcm.resize(frames);
        for (size_t i = 0; i < frames; i++) {
            const int s0 = samples[2 * i + 0];
            const int s1 = samples[2 * i + 1];
            out_pcm[i] = (s0 + s1) / 65536.0f;
        }
    }

    LOGI("WAV read OK: pcm_samples=%zu sr=%d", out_pcm.size(), out_sr);
    return true;
}

extern "C"
JNIEXPORT jstring JNICALL
Java_com_example_san_whisper_WhisperEngine_transcribeWavNative(
        JNIEnv* env,
        jobject /*thiz*/,
        jstring modelPath,
        jstring wavPath,
        jstring language
) {
    const std::string model = jstr(env, modelPath);
    const std::string wav   = jstr(env, wavPath);
    const std::string lang  = jstr(env, language);

    LOGI("transcribeWavNative model=%s wav=%s lang=%s",
         model.c_str(), wav.c_str(), lang.c_str());

    std::vector<float> pcm;
    int sr = 0;

    if (!read_wav_16bit_pcm(wav.c_str(), pcm, sr)) {
        return env->NewStringUTF("ERROR: Ne mogu da procitam WAV (proveri da li postoji i da nije prazan)");
    }

    if (sr != 16000) {
        LOGE("Bad sample rate: %d (need 16000)", sr);
        return env->NewStringUTF("ERROR: WAV mora biti 16kHz");
    }
    if (pcm.empty()) {
        LOGE("PCM empty after parse");
        return env->NewStringUTF("ERROR: WAV je prazan");
    }

    whisper_context* ctx = whisper_init_from_file(model.c_str());
    if (!ctx) {
        LOGE("Failed to init whisper context");
        return env->NewStringUTF("ERROR: Ne mogu da ucitam model");
    }

    whisper_full_params p = whisper_full_default_params(WHISPER_SAMPLING_GREEDY);
    p.n_threads = 2;
    p.translate = false;
    p.language = lang.empty() ? "sr" : lang.c_str();

    const int ret = whisper_full(ctx, p, pcm.data(), (int)pcm.size());
    if (ret != 0) {
        LOGE("whisper_full failed ret=%d", ret);
        whisper_free(ctx);
        return env->NewStringUTF("ERROR: whisper_full failed");
    }

    std::ostringstream out;
    const int n = whisper_full_n_segments(ctx);
    for (int i = 0; i < n; i++) {
        out << whisper_full_get_segment_text(ctx, i);
    }

    whisper_free(ctx);

    const std::string result = out.str();
    LOGI("Transcription OK, chars=%zu", result.size());

    return env->NewStringUTF(result.c_str());
}
#include "Common.h"
#include "test.h"

#include <array>
#include <cmath>
#include <cstdio>
#include <cstdint>
#include <fstream>
#include <iostream>
#include <string>

namespace {
constexpr std::size_t kLegacyBufferSize = 4096;
constexpr double kExpectedPitch = 135.14011716294561;
constexpr double kExpectedDuration = 7.55;
constexpr double kExpectedStrength = 84.90095880533617;

void writeLittleEndian(std::ostream& output, std::uint32_t value, int byteCount) {
    for (int index = 0; index < byteCount; ++index) {
        output.put(static_cast<char>((value >> (index * 8)) & 0xff));
    }
}

bool convertLikeLegacyWrapper(const std::string& pcmPath, const std::string& wavPath) {
    std::ifstream input(pcmPath, std::ios::binary);
    if (!input) return false;

    std::array<char, kLegacyBufferSize> buffer{};
    std::string converted;
    while (input) {
        input.read(buffer.data(), buffer.size());
        const auto size = input.gcount();
        if (size <= 0) break;
        for (std::streamsize index = 0; index < size; index += 2) {
            std::swap(buffer[static_cast<std::size_t>(index)], buffer[static_cast<std::size_t>(index + 1)]);
        }
        converted.append(buffer.data(), buffer.size());
    }

    std::ofstream output(wavPath, std::ios::binary);
    if (!output) return false;
    output.write("RIFF", 4);
    writeLittleEndian(output, static_cast<std::uint32_t>(converted.size() + 36), 4);
    output.write("WAVEfmt ", 8);
    writeLittleEndian(output, 16, 4);
    writeLittleEndian(output, 1, 2);
    writeLittleEndian(output, 1, 2);
    writeLittleEndian(output, 16000, 4);
    writeLittleEndian(output, 32000, 4);
    writeLittleEndian(output, 2, 2);
    writeLittleEndian(output, 16, 2);
    output.write("data", 4);
    writeLittleEndian(output, static_cast<std::uint32_t>(converted.size()), 4);
    output.write(converted.data(), static_cast<std::streamsize>(converted.size()));
    return output.good();
}

bool near(double actual, double expected, double tolerance) {
    return std::isfinite(actual) && std::abs(actual - expected) <= tolerance;
}
}  // namespace

int main(int argc, char** argv) {
    if (argc != 6) {
        std::cerr << "usage: <input.pcm> <output.wav> <range> <model> <work-prefix>\n";
        return 2;
    }
    const std::string pcmPath = argv[1];
    const std::string wavPath = argv[2];
    const std::string rangePath = argv[3];
    const std::string modelPath = argv[4];
    const std::string featurePath = std::string(argv[5]) + ".txt";
    const std::string scaledPath = std::string(argv[5]) + ".scale";

    if (!convertLikeLegacyWrapper(pcmPath, wavPath)) {
        std::cerr << "conversion_failed\n";
        return 3;
    }

    float front = 0.0f;
    float end = 0.0f;
    double pitch = 0.0;
    double duration = 0.0;
    double strength = 0.0;
    int tone = 0;
    std::cerr << "probe:silence\n";
    const int silence = GetFrontEnd(wavPath.c_str(), &front, &end);
    std::cerr << "probe:pitch\n";
    const int pitchStatus = DetectVoicePitch(wavPath.c_str(), &pitch);
    std::cerr << "probe:duration\n";
    const int durationStatus = DetectVoiceDuration(wavPath.c_str(), &duration);
    std::cerr << "probe:strength\n";
    const int strengthStatus = DetectVoiceStrength(wavPath.c_str(), &strength);
    std::cerr << "probe:tone\n";
    const int toneStatus = DetectToneWithResources(
        wavPath.c_str(), rangePath.c_str(), featurePath.c_str(),
        scaledPath.c_str(), modelPath.c_str(), &tone);

    const std::string missingPath = std::string(argv[5]) + ".missing.wav";
    const std::string invalidPath = std::string(argv[5]) + ".invalid.wav";
    {
        std::ofstream invalid(invalidPath, std::ios::binary);
        invalid.write("not-a-wav", 9);
    }
    double rejectedValue = 0.0;
    const int missingStatus = DetectVoicePitch(missingPath.c_str(), &rejectedValue);
    const int invalidStatus = DetectVoicePitch(invalidPath.c_str(), &rejectedValue);
    std::remove(invalidPath.c_str());

    std::cout.precision(17);
    std::cout << "silence=" << silence << '\n';
    std::cout << "pitch=" << pitch << '\n';
    std::cout << "duration=" << duration << '\n';
    std::cout << "strength=" << strength << '\n';
    std::cout << "tone=" << tone << '\n';
    std::cout << "status=" << pitchStatus << ',' << durationStatus << ','
              << strengthStatus << ',' << toneStatus << '\n';
    std::cout << "rejected_status=" << missingStatus << ',' << invalidStatus << '\n';

    const bool valid =
        silence == 1 &&
        pitchStatus == S_SUCC && near(pitch, kExpectedPitch, 1e-6) &&
        durationStatus == S_SUCC && near(duration, kExpectedDuration, 1e-9) &&
        strengthStatus == S_SUCC && near(strength, kExpectedStrength, 1e-6) &&
        toneStatus == S_SUCC && tone == 1 &&
        missingStatus != S_SUCC && invalidStatus != S_SUCC;
    return valid ? 0 : 4;
}

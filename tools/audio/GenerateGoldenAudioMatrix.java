import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;

public final class GenerateGoldenAudioMatrix {
    private static final int SAMPLE_RATE = 16_000;
    private static final int BLOCK_SAMPLES = 2_048;

    private GenerateGoldenAudioMatrix() {}

    public static void main(String[] args) throws Exception {
        if (args.length != 1) throw new IllegalArgumentException("Usage: <output-directory>");
        File output = new File(args[0]).getCanonicalFile();
        if (!output.mkdirs() && !output.isDirectory()) throw new IOException("Cannot create " + output);
        String[] existing = output.list();
        if (existing == null || existing.length != 0) {
            throw new IOException("Output directory must be empty: " + output);
        }

        Map<String, short[]> samples = new LinkedHashMap<>();
        samples.put("silence", new short[BLOCK_SAMPLES * 8]);
        samples.put("noise", noise(BLOCK_SAMPLES * 8, 4_000));
        samples.put("pitch-low", tone(BLOCK_SAMPLES * 8, 110.0, 110.0, 8_000));
        samples.put("pitch-normal", tone(BLOCK_SAMPLES * 8, 220.0, 220.0, 8_000));
        samples.put("pitch-high", tone(BLOCK_SAMPLES * 8, 440.0, 440.0, 8_000));
        samples.put("duration-short", tone(BLOCK_SAMPLES * 4, 220.0, 220.0, 8_000));
        samples.put("duration-normal", tone(BLOCK_SAMPLES * 8, 220.0, 220.0, 8_000));
        samples.put("duration-long", tone(BLOCK_SAMPLES * 16, 220.0, 220.0, 8_000));
        samples.put("strength-quiet", tone(BLOCK_SAMPLES * 8, 220.0, 220.0, 2_000));
        samples.put("strength-normal", tone(BLOCK_SAMPLES * 8, 220.0, 220.0, 8_000));
        samples.put("strength-loud", tone(BLOCK_SAMPLES * 8, 220.0, 220.0, 20_000));
        samples.put("tone-1", contour(BLOCK_SAMPLES * 16, new double[] {220, 220}, 10_000));
        samples.put("tone-2", contour(BLOCK_SAMPLES * 16, new double[] {150, 270}, 10_000));
        samples.put("tone-3", contour(BLOCK_SAMPLES * 16, new double[] {220, 120, 230}, 10_000));
        samples.put("tone-4", contour(BLOCK_SAMPLES * 16, new double[] {290, 110}, 10_000));
        samples.put("vowel-a", vowel(BLOCK_SAMPLES * 8, 140, new double[] {800, 1_150, 2_900}));
        samples.put("vowel-o", vowel(BLOCK_SAMPLES * 8, 140, new double[] {500, 900, 2_600}));
        samples.put("vowel-e", vowel(BLOCK_SAMPLES * 8, 140, new double[] {500, 1_700, 2_500}));
        samples.put("vowel-i", vowel(BLOCK_SAMPLES * 8, 140, new double[] {300, 2_200, 3_000}));
        samples.put("vowel-u", vowel(BLOCK_SAMPLES * 8, 140, new double[] {350, 800, 2_200}));
        samples.put("vowel-v", vowel(BLOCK_SAMPLES * 8, 140, new double[] {300, 1_700, 2_200}));

        StringBuilder manifest = new StringBuilder("name\tsamples\tpcmBytes\tdurationSeconds\n");
        for (Map.Entry<String, short[]> entry : samples.entrySet()) {
            File pcm = new File(output, entry.getKey() + ".pcm");
            File wav = new File(output, entry.getKey() + ".wav");
            writeBigEndianPcm(pcm, entry.getValue());
            writeLittleEndianWav(wav, entry.getValue());
            manifest.append(entry.getKey()).append('\t')
                    .append(entry.getValue().length).append('\t')
                    .append(entry.getValue().length * 2).append('\t')
                    .append(entry.getValue().length / (double) SAMPLE_RATE).append('\n');
        }
        try (FileOutputStream stream = new FileOutputStream(new File(output, "samples.tsv"))) {
            stream.write(manifest.toString().getBytes(StandardCharsets.UTF_8));
        }
    }

    private static short[] noise(int count, int amplitude) {
        short[] result = new short[count];
        int state = 0x13579BDF;
        for (int index = 0; index < count; index++) {
            state ^= state << 13;
            state ^= state >>> 17;
            state ^= state << 5;
            result[index] = (short) (((state & 0xFFFF) / 32767.5 - 1.0) * amplitude);
        }
        return result;
    }

    private static short[] tone(int count, double startHz, double endHz, int amplitude) {
        return contour(count, new double[] {startHz, endHz}, amplitude);
    }

    private static short[] contour(int count, double[] points, int amplitude) {
        short[] result = new short[count];
        double phase = 0.0;
        for (int index = 0; index < count; index++) {
            double position = index / (double) (count - 1);
            double frequency = interpolate(points, position);
            phase += 2.0 * Math.PI * frequency / SAMPLE_RATE;
            double envelope = edgeEnvelope(index, count);
            double value = Math.sin(phase) + 0.35 * Math.sin(2 * phase) + 0.15 * Math.sin(3 * phase);
            result[index] = clamp(value / 1.5 * amplitude * envelope);
        }
        return result;
    }

    private static short[] vowel(int count, double fundamentalHz, double[] formants) {
        short[] result = new short[count];
        int harmonics = (int) (4_000 / fundamentalHz);
        double[] weights = new double[harmonics + 1];
        double total = 0;
        for (int harmonic = 1; harmonic <= harmonics; harmonic++) {
            double frequency = harmonic * fundamentalHz;
            double weight = 0;
            for (double formant : formants) {
                double bandwidth = formant < 1_000 ? 90 : 140;
                double distance = (frequency - formant) / bandwidth;
                weight += Math.exp(-0.5 * distance * distance);
            }
            weight += 0.03 / harmonic;
            weights[harmonic] = weight;
            total += weight;
        }
        for (int index = 0; index < count; index++) {
            double time = index / (double) SAMPLE_RATE;
            double value = 0;
            for (int harmonic = 1; harmonic <= harmonics; harmonic++) {
                value += weights[harmonic] * Math.sin(2 * Math.PI * harmonic * fundamentalHz * time);
            }
            result[index] = clamp(value / total * 18_000 * edgeEnvelope(index, count));
        }
        return result;
    }

    private static double interpolate(double[] points, double position) {
        double scaled = position * (points.length - 1);
        int left = Math.min((int) scaled, points.length - 2);
        double fraction = scaled - left;
        return points[left] + (points[left + 1] - points[left]) * fraction;
    }

    private static double edgeEnvelope(int index, int count) {
        int edge = Math.min(SAMPLE_RATE / 50, count / 4);
        if (index < edge) return 0.5 - 0.5 * Math.cos(Math.PI * index / edge);
        if (index >= count - edge) return 0.5 - 0.5 * Math.cos(Math.PI * (count - 1 - index) / edge);
        return 1.0;
    }

    private static short clamp(double value) {
        return (short) Math.max(Short.MIN_VALUE, Math.min(Short.MAX_VALUE, Math.round(value)));
    }

    private static void writeBigEndianPcm(File file, short[] samples) throws IOException {
        try (DataOutputStream output = new DataOutputStream(new FileOutputStream(file))) {
            for (short sample : samples) output.writeShort(sample);
        }
    }

    private static void writeLittleEndianWav(File file, short[] samples) throws IOException {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream(44 + samples.length * 2);
        bytes.write(wavHeader(samples.length * 2));
        for (short sample : samples) {
            bytes.write(sample & 0xFF);
            bytes.write((sample >>> 8) & 0xFF);
        }
        try (FileOutputStream output = new FileOutputStream(file)) {
            bytes.writeTo(output);
        }
    }

    private static byte[] wavHeader(int pcmBytes) {
        byte[] header = new byte[44];
        ascii(header, 0, "RIFF");
        littleEndian(header, 4, pcmBytes + 36, 4);
        ascii(header, 8, "WAVEfmt ");
        littleEndian(header, 16, 16, 4);
        littleEndian(header, 20, 1, 2);
        littleEndian(header, 22, 1, 2);
        littleEndian(header, 24, SAMPLE_RATE, 4);
        littleEndian(header, 28, SAMPLE_RATE * 2, 4);
        littleEndian(header, 32, 2, 2);
        littleEndian(header, 34, 16, 2);
        ascii(header, 36, "data");
        littleEndian(header, 40, pcmBytes, 4);
        return header;
    }

    private static void ascii(byte[] target, int offset, String value) {
        byte[] bytes = value.getBytes(StandardCharsets.US_ASCII);
        System.arraycopy(bytes, 0, target, offset, bytes.length);
    }

    private static void littleEndian(byte[] target, int offset, long value, int count) {
        for (int index = 0; index < count; index++) target[offset + index] = (byte) (value >>> (8 * index));
    }
}

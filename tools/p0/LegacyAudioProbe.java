import com.example.libdetecttone.libdetecttone;
import com.iscas.mrecorder.HcopyJni;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;

public final class LegacyAudioProbe {
    private LegacyAudioProbe() {}

    public static void main(String[] args) throws Exception {
        if (args.length != 4) {
            throw new IllegalArgumentException("Usage: <input.pcm> <output.wav> <config-plp> <output.plp>");
        }

        File convertedPcm = new File(args[1] + ".converted.pcm");
        convertEndianLikeLegacyWrapper(new File(args[0]), convertedPcm);
        writeWav(convertedPcm, new File(args[1]));

        System.out.println("silence=" + libdetecttone.ShowGetFrontEnd(args[1]));
        System.out.println("pitch=" + libdetecttone.ShowVoicePitch(args[1]));
        System.out.println("duration=" + libdetecttone.ShowToneDuration(args[1]));
        System.out.println("strength=" + libdetecttone.ShowVoiceStrength(args[1]));
        System.out.println("tone=" + libdetecttone.ShowTone(args[1]));

        HcopyJni hcopy = new HcopyJni();
        System.out.println("hcopyInit=" + hcopy.init(args[2], args[2], args[2]));
        System.out.println("hcopy=" + hcopy.hcopy(args[1], args[2], args[3]));
        File plp = new File(args[3]);
        System.out.println("plpBytes=" + (plp.isFile() ? plp.length() : -1));
    }

    private static void convertEndianLikeLegacyWrapper(File source, File target) throws IOException {
        byte[] buffer = new byte[4096];
        try (FileInputStream input = new FileInputStream(source);
             FileOutputStream output = new FileOutputStream(target)) {
            int size = input.read(buffer);
            while (size != -1) {
                for (int i = 0; i < size; i += 2) {
                    byte value = buffer[i];
                    buffer[i] = buffer[i + 1];
                    buffer[i + 1] = value;
                }
                output.write(buffer, 0, buffer.length);
                size = input.read(buffer);
            }
        }
    }

    private static void writeWav(File pcm, File wav) throws IOException {
        long pcmSize = pcm.length();
        try (FileOutputStream output = new FileOutputStream(wav);
             FileInputStream input = new FileInputStream(pcm)) {
            output.write(wavHeader(pcmSize));
            byte[] buffer = new byte[4096];
            int size;
            while ((size = input.read(buffer)) != -1) {
                output.write(buffer, 0, size);
            }
        }
    }

    private static byte[] wavHeader(long pcmSize) {
        byte[] header = new byte[44];
        putAscii(header, 0, "RIFF");
        putLittleEndian(header, 4, pcmSize + 36, 4);
        putAscii(header, 8, "WAVEfmt ");
        putLittleEndian(header, 16, 16, 4);
        putLittleEndian(header, 20, 1, 2);
        putLittleEndian(header, 22, 1, 2);
        putLittleEndian(header, 24, 16000, 4);
        putLittleEndian(header, 28, 32000, 4);
        putLittleEndian(header, 32, 2, 2);
        putLittleEndian(header, 34, 16, 2);
        putAscii(header, 36, "data");
        putLittleEndian(header, 40, pcmSize, 4);
        return header;
    }

    private static void putAscii(byte[] target, int offset, String value) {
        byte[] bytes = value.getBytes(StandardCharsets.US_ASCII);
        System.arraycopy(bytes, 0, target, offset, bytes.length);
    }

    private static void putLittleEndian(byte[] target, int offset, long value, int bytes) {
        for (int i = 0; i < bytes; i++) {
            target[offset + i] = (byte) ((value >> (8 * i)) & 0xff);
        }
    }
}

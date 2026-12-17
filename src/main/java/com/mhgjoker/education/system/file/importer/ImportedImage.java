package com.mhgjoker.education.system.file.importer;

import java.util.Base64;
import java.util.Optional;

/** Ảnh trình duyệt hiển thị được. Định dạng xác định theo nội dung file, không tin tên hoặc content type gửi lên. */
public record ImportedImage(byte[] data, String contentType, String extension) {

    public static Optional<ImportedImage> detect(byte[] data) {
        if (data == null || data.length < 12) return Optional.empty();
        if (startsWith(data, 0x89, 'P', 'N', 'G')) return Optional.of(new ImportedImage(data, "image/png", ".png"));
        if (startsWith(data, 0xFF, 0xD8, 0xFF)) return Optional.of(new ImportedImage(data, "image/jpeg", ".jpg"));
        if (startsWith(data, 'G', 'I', 'F', '8')) return Optional.of(new ImportedImage(data, "image/gif", ".gif"));
        if (startsWith(data, 'R', 'I', 'F', 'F') && data[8] == 'W' && data[9] == 'E' && data[10] == 'B' && data[11] == 'P') {
            return Optional.of(new ImportedImage(data, "image/webp", ".webp"));
        }
        return Optional.empty();
    }

    public String toDataUri() {
        return "data:" + contentType + ";base64," + Base64.getEncoder().encodeToString(data);
    }

    private static boolean startsWith(byte[] data, int... signature) {
        for (int i = 0; i < signature.length; i++) if ((data[i] & 0xFF) != signature[i]) return false;
        return true;
    }
}

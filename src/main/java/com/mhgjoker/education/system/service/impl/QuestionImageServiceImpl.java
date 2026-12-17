package com.mhgjoker.education.system.service.impl;

import com.mhgjoker.education.system.file.importer.ImportedImage;
import com.mhgjoker.education.system.integration.MinioChannel;
import com.mhgjoker.education.system.service.QuestionImageService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class QuestionImageServiceImpl implements QuestionImageService {
    private static final String BUCKET = "education";
    private static final String FOLDER = "questions";
    private static final int MAX_BYTES = 5 * 1024 * 1024;

    private final MinioChannel minioChannel;

    @Override
    public String upload(byte[] data) {
        if (data.length > MAX_BYTES) throw new IllegalArgumentException("Ảnh vượt quá 5 MB.");
        return store(ImportedImage.detect(data)
                .orElseThrow(() -> new IllegalArgumentException("Chỉ nhận ảnh PNG, JPG, WEBP hoặc GIF.")));
    }

    @Override
    public String store(ImportedImage image) {
        return minioChannel.upload(BUCKET, FOLDER, image.data(), image.contentType(), image.extension());
    }
}

package com.mhgjoker.education.system.service;

import com.mhgjoker.education.system.file.importer.ImportedImage;

public interface QuestionImageService {

    /** Kiểm tra nội dung là ảnh web hợp lệ rồi lưu, trả về URL công khai. */
    String upload(byte[] data);

    String store(ImportedImage image);
}

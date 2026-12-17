package com.mhgjoker.education.system.integration;

import io.minio.*;
import io.minio.messages.Item;
import jakarta.validation.constraints.NotBlank;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import com.mhgjoker.education.system.config.properties.MinioProperties;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayInputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

@Slf4j
@Component
@RequiredArgsConstructor
public class MinioChannel {
    private static final Set<String> ALLOWED_CONTENT_TYPES = Set.of(
            "image/jpeg", "image/png", "image/webp",
            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
    private final MinioClient minioClient;
    private final MinioProperties minioProperties;
    @SneakyThrows
    private void createBucket(final String name){
        final var found = minioClient.bucketExists(
                BucketExistsArgs
                        .builder()
                        .bucket(name)
                        .build()
        );

        if(!found){
            minioClient.makeBucket(
                    MakeBucketArgs
                            .builder()
                            .bucket(name)
                            .build()
            );

            final var policy = """
                        {
                          "Version": "2012-10-17",
                          "Statement": [
                           {
                              "Effect": "Allow",
                              "Principal": "*",
                              "Action": "s3:GetObject",
                              "Resource": "arn:aws:s3:::%s/*"
                            }
                          ]
                        }
                    """.formatted(name);
            minioClient.setBucketPolicy(
                    SetBucketPolicyArgs
                            .builder()
                            .bucket(name)
                            .config(policy)
                            .build()
            );
        }else {
            log.info("Bucket %s đã tồn tại.".formatted(name));
        }
    }

    @SneakyThrows
    public void delete(String bucket,String folder){

        Iterable<Result<Item>> items = minioClient.listObjects(
                ListObjectsArgs.builder()
                        .bucket(bucket)
                        .prefix(folder)
                        .recursive(true)
                        .build()
        );

        List<String> objectsToDelete = new ArrayList<>();
        for (Result<Item> item : items) {
            objectsToDelete.add(item.get().objectName());
        }

        for (String objectName : objectsToDelete) {
            minioClient.removeObject(
                    RemoveObjectArgs.builder()
                            .bucket(bucket)
                            .object(objectName)
                            .build()
            );
            log.info("Deleted file: {} from bucket: {}", objectName, bucket);

        }
    }

    @SneakyThrows
    public void delete(String bucket,String folder,List<String> filesName){


        for (var objectName : filesName){
            try {
                if(objectName.trim().isEmpty()){
                    continue;
                }
                if(!objectName.contains(folder)){
                    objectName = folder + "/" + objectName;
                }
                minioClient.removeObject(
                        RemoveObjectArgs.builder()
                                .bucket(bucket)
                                .object(objectName)
                                .build()
                );
            }catch(Exception e){
                System.out.println(e.getMessage());
            }
        }
    }

    @SneakyThrows
    public List<String> getExistFileNameInFolder(String bucket,String folder){
        Iterable<Result<Item>> items = minioClient.listObjects(
                ListObjectsArgs.builder()
                        .bucket(bucket)
                        .prefix(folder)
                        .recursive(true)
                        .build()
        );

        List<String> existedObjects = new ArrayList<>();
        for (Result<Item> item : items) {
            existedObjects.add(item.get().objectName());
        }

        return existedObjects;
    }

    @SneakyThrows
    public String upload(@NotBlank final String bucket, @NonNull final String folder,@NonNull final MultipartFile file){

        if (!bucket.matches("[a-z0-9][a-z0-9.-]{2,62}")
                || !folder.matches("[A-Za-z0-9][A-Za-z0-9/_-]{0,127}")
                || folder.contains("..")) {
            throw new IllegalArgumentException("Đường dẫn lưu file không hợp lệ");
        }
        String contentType = file.getContentType();
        if (file.isEmpty() || contentType == null || !ALLOWED_CONTENT_TYPES.contains(contentType)) {
            throw new IllegalArgumentException("Định dạng file không được hỗ trợ");
        }

        createBucket(bucket);
        log.info("Bucket: {}, name: {} ,file size: {}", bucket, file.getOriginalFilename() ,file.getSize());

        String originalName = Objects.requireNonNullElse(file.getOriginalFilename(), "file");
        String safeName = originalName.replace('\\', '/');
        safeName = safeName.substring(safeName.lastIndexOf('/') + 1);
        String extension = safeName.contains(".")
                ? safeName.substring(safeName.lastIndexOf('.')).toLowerCase()
                : "";
        final var fileName = UUID.randomUUID() + extension;
        String objectName = folder + "/" + fileName;

        if (doesFileExist(bucket, objectName)) {
            log.warn("File already exists: {}", objectName);
            throw new RuntimeException("File already exists in the folder: " + objectName);
        }

        try {
             minioClient.putObject(
                    PutObjectArgs.builder()
                            .bucket(bucket)
                            .object(objectName)
                            .contentType(contentType)
                            .stream(file.getInputStream(), file.getSize(), -1)
                            .build()
            );
        } catch (Exception ex) {
            log.error("Error saving file \n {} ", ex.getMessage());
            throw new RuntimeException("Khong the upload file");
        }
        String publicUrl = minioProperties.getPublicUrl().replaceAll("/+$", "");
        return publicUrl + "/" + bucket + "/" + objectName;
    }

    /** Lưu nội dung đã được kiểm tra định dạng ở tầng gọi, trả về URL công khai. */
    @SneakyThrows
    public String upload(String bucket, String folder, byte[] data, String contentType, String extension) {
        createBucket(bucket);
        String objectName = folder + "/" + UUID.randomUUID() + extension;
        minioClient.putObject(PutObjectArgs.builder()
                .bucket(bucket)
                .object(objectName)
                .contentType(contentType)
                .stream(new ByteArrayInputStream(data), data.length, -1)
                .build());
        return minioProperties.getPublicUrl().replaceAll("/+$", "") + "/" + bucket + "/" + objectName;
    }

    @SneakyThrows
    public boolean doesFileExist(@NotBlank String bucket, @NotBlank String objectName) {
        try {
            // Kiểm tra xem đối tượng (tệp) có tồn tại hay không
            minioClient.statObject(
                    StatObjectArgs.builder()
                            .bucket(bucket)
                            .object(objectName)
                            .build()
            );
            return true; // Tệp tồn tại
        } catch (io.minio.errors.ErrorResponseException ex) {
            if ("NoSuchKey".equals(ex.errorResponse().code())) {
                return false; // Tệp không tồn tại
            }
            // Nếu lỗi không phải "NoSuchKey", ném lỗi để xử lý
            throw ex;
        }
    }

    public void copyAndDelete(String bucket, String tempFolder, String finalFolder) {
        try {

            Iterable<Result<Item>> results = minioClient.listObjects(
                    ListObjectsArgs.builder()
                            .bucket(bucket)
                            .prefix(tempFolder)
                            .recursive(true)
                            .build()
            );

            for (Result<Item> result : results) {
                Item item = result.get();
                String tempFileName = item.objectName();
                String finalFileName = tempFileName.replace(tempFolder, finalFolder);

                // Copy file
                minioClient.copyObject(
                        CopyObjectArgs.builder()
                                .bucket(bucket)
                                .object(finalFileName)
                                .source(CopySource
                                        .builder()
                                        .bucket(bucket)
                                        .object(tempFileName)
                                        .build())
                                .build()
                );

                // Xóa file tạm
                delete(bucket, tempFolder);
            }
        } catch (Exception e) {
            throw new RuntimeException("Lỗi trong quá trình đổi tên và xóa file: " + e.getMessage());
        }
    }
}

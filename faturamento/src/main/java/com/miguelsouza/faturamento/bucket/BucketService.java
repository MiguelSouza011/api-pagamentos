package com.miguelsouza.faturamento.bucket;

import com.miguelsouza.faturamento.config.props.MinioProps;
import com.miguelsouza.faturamento.exceptions.BucketStorageException;
import com.miguelsouza.faturamento.validator.FileValidator;
import io.minio.GetPresignedObjectUrlArgs;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import io.minio.http.Method;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.util.concurrent.TimeUnit;

@Service
@RequiredArgsConstructor
public class BucketService {

    private final MinioClient minioClient;
    private final MinioProps minioProps;
    private final FileValidator<MultipartFile> fileValidator;

    public void upload(MultipartFile file) {
        fileValidator.validate(file);
        String fileName = file.getOriginalFilename();

        MediaType mediaType = resolveMediaType(file.getContentType());

        try (InputStream inputStream = file.getInputStream()) {
            var bucketFile = new BucketFile(
                    fileName,
                    inputStream,
                    mediaType,
                    file.getSize()
            );
            var object = PutObjectArgs.builder()
                    .bucket(minioProps.getBucketName())
                    .object(bucketFile.name())
                    .stream(bucketFile.is(), bucketFile.size(), -1)
                    .contentType(bucketFile.type().toString())
                    .build();
            minioClient.putObject(object);

        } catch (IOException ex) {
            throw new BucketStorageException(
                    "Failed to read uploaded file",
                    ex
            );
        } catch (Exception ex) {
            throw new BucketStorageException(
                    "Failed to upload file to object storage",
                    ex
            );
        }
    }

    public String getUrl(String fileName) {
        if (fileName == null || fileName.isBlank()) {
            throw new IllegalArgumentException(
                    "File name is required"
            );
        }
        try {
            var object = GetPresignedObjectUrlArgs.builder()
                    .method(Method.GET)
                    .bucket(minioProps.getBucketName())
                    .object(fileName)
                    .expiry(7, TimeUnit.DAYS)
                    .build();
            return minioClient.getPresignedObjectUrl(object);
        } catch (Exception ex) {
            throw new BucketStorageException(
                    "Failed to generate file URL",
                    ex
            );
        }
    }
    private MediaType resolveMediaType(String contentType) {

        if (contentType == null || contentType.isBlank()) {
            return MediaType.APPLICATION_OCTET_STREAM;
        }

        try {
            return MediaType.parseMediaType(contentType);
        } catch (org.springframework.http.InvalidMediaTypeException ex) {
            return MediaType.APPLICATION_OCTET_STREAM;
        }
    }

    public void upload(BucketFile file) {
        try (InputStream inputStream = file.is()) {

            var object = PutObjectArgs.builder()
                    .bucket(minioProps.getBucketName())
                    .object(file.name())
                    .stream(inputStream, file.size(), -1)
                    .contentType(file.type().toString())
                    .build();

            minioClient.putObject(object);

        } catch (Exception ex) {
            throw new BucketStorageException(
                    "Failed to upload file to object storage",
                    ex
            );
        }
    }
}


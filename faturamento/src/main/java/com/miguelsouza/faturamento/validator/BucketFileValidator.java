package com.miguelsouza.faturamento.validator;

import com.miguelsouza.faturamento.bucket.BucketProperties;
import com.miguelsouza.faturamento.exceptions.InvalidBucketFileException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

@Component
@RequiredArgsConstructor
public class BucketFileValidator implements FileValidator<MultipartFile> {

    private final BucketProperties properties;

    @Override
    public void validate(MultipartFile file) {

        validateFile(file);
        validateFileName(file);
        validateFileSize(file);
    }

    private void validateFile(MultipartFile file) {

        if (file == null || file.isEmpty()) {
            throw new InvalidBucketFileException(
                    "File cannot be null or empty"
            );
        }
    }

    private void validateFileName(MultipartFile file) {

        String fileName = file.getOriginalFilename();

        if (fileName == null || fileName.isBlank()) {
            throw new InvalidBucketFileException(
                    "File name is required"
            );
        }

        if (fileName.contains("/") || fileName.contains("\\")) {
            throw new InvalidBucketFileException(
                    "Invalid file name"
            );
        }
    }

    private void validateFileSize(MultipartFile file) {

        if (file.getSize() > properties.maxFileSize()) {
            throw new InvalidBucketFileException(
                    "File exceeds the maximum allowed size"
            );
        }
    }
}

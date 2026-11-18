package com.eyatrooz.watch_store.common.storage;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class S3StorageService implements StorageService {

    private final S3Client s3Client;

    @Value("${app.storage.bucket}")
    private String bucket;

    @Value("${app.storage.public-url}")
    private String publicUrl;

    @Override
    // Stores the file under folder/<random id> and returns its public URL
    public String upload(String folder, MultipartFile file){
        String key = folder + "/" + UUID.randomUUID();

        try (var input = file.getInputStream()){
            s3Client.putObject(request -> request.bucket(bucket).key(key).contentType(file.getContentType()),
                    RequestBody.fromInputStream(input, file.getSize()));
        } catch (IOException e){
            throw new UncheckedIOException("Couldn't read the uploaded file", e);
        }

        log.info("------ Image uploaded: key={}, size={} ------", key, file.getSize());

        return publicUrl + "/" + key;
    }

    @Override
    // Deletes the file behind a URL returned by upload
    public void delete(String url) {

        String key = url.substring(publicUrl.length() + 1);
        s3Client.deleteObject(request -> request.bucket(bucket).key(key));

        log.info("------ Image deleted: key={} ------", key);
    }
}

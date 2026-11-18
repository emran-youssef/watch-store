package com.eyatrooz.watch_store.common.storage;

import org.springframework.web.multipart.MultipartFile;

public interface StorageService {

    String upload(String folder, MultipartFile file);

    void delete(String url);
}

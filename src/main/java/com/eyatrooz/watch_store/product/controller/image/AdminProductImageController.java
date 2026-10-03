package com.eyatrooz.watch_store.product.controller.image;

import com.eyatrooz.watch_store.product.dto.image.ProductImageResponse;
import com.eyatrooz.watch_store.product.service.image.AdminProductImageService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/admin/products/{id}/images")
public class AdminProductImageController {

    private final AdminProductImageService adminProductImageService;

    // file is optional here so a missing file gets the friendly INVALID_FILE message from ImageValidator
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ProductImageResponse> upload(@PathVariable Long id, @RequestParam(required = false) MultipartFile file){
        return ResponseEntity.status(HttpStatus.CREATED).body(adminProductImageService.upload(id, file));
    }

    @DeleteMapping("/{imageId}")
    public ResponseEntity<Void> delete(@PathVariable Long id, @PathVariable Long imageId){
        adminProductImageService.delete(id, imageId);
        return ResponseEntity.noContent().build();
    }
}

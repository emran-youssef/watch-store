package com.eyatrooz.watch_store.product.service.image;

import com.eyatrooz.watch_store.common.error.ErrorType;
import com.eyatrooz.watch_store.common.error.exception.ApiException;
import com.eyatrooz.watch_store.common.storage.ImageValidator;
import com.eyatrooz.watch_store.common.storage.StorageService;
import com.eyatrooz.watch_store.product.dto.image.ProductImageResponse;
import com.eyatrooz.watch_store.product.entity.ProductImage;
import com.eyatrooz.watch_store.product.repository.ProductImageRepository;
import com.eyatrooz.watch_store.product.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Slf4j
@Service
@RequiredArgsConstructor
public class AdminProductImageService {

    private static final int MAX_IMAGES = 5;
    private final StorageService storageService;

    private final ProductRepository productRepository;
    private final ProductImageRepository productImageRepository;


    @Transactional
    public ProductImageResponse upload(Long productId, MultipartFile file){
        var product = productRepository.findAvailableProduct(productId)
                .orElseThrow(()-> new ApiException(
                        ErrorType.NOT_FOUND, "Couldn't find this product"));

        ImageValidator.validate(file);

        if (productImageRepository.countByProduct_Id(productId) >= MAX_IMAGES)
            throw new ApiException(
                    ErrorType.VALIDATION_FAILED,
                    "A product can have at most " + MAX_IMAGES + " images");

        String imageUrl = storageService.upload("products/" + productId, file);
        var image = productImageRepository.save(ProductImage.create(product, imageUrl));

        log.info("------ Product image added: productId={}, imageId={} ------",
                productId, image.getId());

        return ProductImageResponse.from(image);
    }

    // The image must belong to this product; removes the row and the file in storage
    @Transactional
    public void delete(Long productId, Long imageId){
        var image = productImageRepository.findByIdAndProduct_Id(imageId, productId)
                .orElseThrow(()-> new ApiException(
                        ErrorType.NOT_FOUND, "Couldn't find this image"));

        productImageRepository.delete(image);
        storageService.delete(image.getImageUrl());

        log.info("------ Product image deleted: productId={}, imageId={} ------", productId, imageId);
    }
}

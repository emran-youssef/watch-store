package com.eyatrooz.watch_store.product.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.eyatrooz.watch_store.product.entity.ProductImage;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface ProductImageRepository extends JpaRepository<ProductImage, Long> {

    long countByProduct_Id(Long productId);

    // Upload order, oldest first (OQ-12)
    List<ProductImage> findByProduct_IdOrderByIdAsc(Long productId);

    Optional<ProductImage> findByIdAndProduct_Id(Long id, Long productId);

    // The oldest image of each given product, which is its thumbnail (OQ-12); one query for a whole page
    @Query("""
            SELECT pi FROM ProductImage pi
            WHERE pi.product.id IN :productIds
              AND pi.id = (SELECT MIN(other.id) FROM ProductImage other WHERE other.product.id = pi.product.id)
            """)
    List<ProductImage> findThumbnails(@Param("productIds") Collection<Long> productIds);
}

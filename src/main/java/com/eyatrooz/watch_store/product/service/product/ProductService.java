package com.eyatrooz.watch_store.product.service.product;

import com.eyatrooz.watch_store.common.dto.PageResponse;
import com.eyatrooz.watch_store.common.error.ErrorType;
import com.eyatrooz.watch_store.common.error.exception.ApiException;
import com.eyatrooz.watch_store.product.dto.image.ProductImageResponse;
import com.eyatrooz.watch_store.product.dto.product.ProductDetail;
import com.eyatrooz.watch_store.product.dto.product.ProductSummary;
import com.eyatrooz.watch_store.product.enums.Gender;
import com.eyatrooz.watch_store.product.enums.Movement;
import com.eyatrooz.watch_store.product.enums.ProductSort;
import com.eyatrooz.watch_store.product.helpers.PageRequests;
import com.eyatrooz.watch_store.product.helpers.ProductSummaryAssembler;
import com.eyatrooz.watch_store.product.repository.InventoryRepository;
import com.eyatrooz.watch_store.product.repository.ProductImageRepository;
import com.eyatrooz.watch_store.product.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

@Slf4j
@Service
@RequiredArgsConstructor
public class ProductService {

    private final ProductRepository productRepository;
    private final InventoryRepository inventoryRepository;
    private final ProductImageRepository productImageRepository;
    private final ProductSummaryAssembler productSummaryAssembler;


    @Transactional(readOnly = true)
    public ProductDetail getProduct(Long productId){
        var inventory = inventoryRepository.findAvailableInventory(productId)
                .orElseThrow(()-> new ApiException(ErrorType.NOT_FOUND, "Couldn't find this product"));

        var images = productImageRepository.findByProduct_IdOrderByIdAsc(productId).stream()
                .map(ProductImageResponse::from).toList();

        log.info("------ Product fetched: id={}, images={} ------", productId, images.size());

        return ProductDetail.from(inventory.getProduct(), inventory.getQuantity(), images);
    }

    @Transactional(readOnly = true)
    public PageResponse<ProductSummary> listAvailableProducts(
            String searchText, String brand, Gender gender, Movement movement,
            BigDecimal minPrice, BigDecimal maxPrice, ProductSort sort, int page, int size){
        // A missing or blank brand means all brands, a missing gender means both, a missing movement or price means any
        String brandFilter = (brand == null || brand.isBlank()) ? null : brand.trim();

        // Gender words in the search text work like in search, but a sent gender wins
        SearchWords words = splitSearchText(searchText);
        Gender genderFilter = (gender != null) ? gender : words.gender();

        // A missing sort means newest first
        ProductSort productSort = (sort == null) ? ProductSort.NEWEST : sort;

        var inventories = inventoryRepository.listAvailableProducts(
                words.text(), brandFilter, genderFilter, movement, minPrice, maxPrice, productSort.name(),
                PageRequests.of(page, size, Sort.unsorted()));

        log.info("------ Products listed: searchText={}, brand={}, gender={}, movement={}, minPrice={}, maxPrice={}, sort={}, page={}, size={}, count={} ------",
                words.text(), brandFilter, genderFilter, movement, minPrice, maxPrice, productSort, page, size, inventories.getNumberOfElements());

        return productSummaryAssembler.toSummaries(inventories);
    }

    // The home page's featured products: the 6 most expensive in-stock ones
    @Transactional(readOnly = true)
    public List<ProductSummary> listFeaturedProducts(){
        var inventories = inventoryRepository.listMostExpensiveProducts();

        log.info("------ Featured products listed: count={} ------", inventories.size());

        return productSummaryAssembler.toSummaries(inventories);
    }

    @Transactional(readOnly = true)
    public PageResponse<ProductSummary> search(String text, int page, int size){
        SearchWords words = splitSearchText(text);

        var inventories = inventoryRepository.search(
                words.text(), words.gender(), PageRequests.of(page, size, ProductSort.NEWEST_FIRST));

        log.info("------ Products searched: searchText={}, gender={}, page={}, size={}, count={} ------",
                words.text(), words.gender(), page, size, inventories.getNumberOfElements());

        return productSummaryAssembler.toSummaries(inventories);
    }

    // Splits search text into a gender (from gender words) and the other words
    private SearchWords splitSearchText(String text){
        if (text == null || text.isBlank())
            return new SearchWords(null, null);

        Set<Gender> genders = EnumSet.noneOf(Gender.class);
        List<String> otherWords = new ArrayList<>();

        // Gender words go to genders, all other words stay as search text
        for (String word : text.trim().split("\\s+")) {
            Gender gender = Gender.fromWord(word);
            if (gender == null) {
                otherWords.add(word);
            } else {
                genders.add(gender);
            }
        }

        // Both genders typed means no gender filter
        Gender gender = genders.size() == 1 ? genders.iterator().next() : null;
        String searchText = otherWords.isEmpty() ? null : String.join(" ", otherWords);

        return new SearchWords(searchText, gender);
    }

    // The search text without gender words, and the gender those words gave
    private record SearchWords(String text, Gender gender) {}

    @Transactional(readOnly = true)
    public List<String> listBrands(){
        var brands = productRepository.findDistinctBrands();
        log.info("------ Brands listed: count={} ------", brands.size());

        return brands;
    }

    @Transactional(readOnly = true)
    // The home page's best sellers: up to 6 in-stock products that sold the most
    public List<ProductSummary> listBestSellingProducts(){
        var inventories = inventoryRepository.listBestSellingProducts();

        log.info("------ Best-selling products listed: count={} ------", inventories.size());

        return productSummaryAssembler.toSummaries(inventories);
    }

    @Transactional(readOnly = true)
    public List<ProductSummary> listSignatureProducts(){
        var inventories = inventoryRepository.listSignatureProducts();

        log.info("------ Signature products listed: count={} ------", inventories.size());

        return productSummaryAssembler.toSummaries(inventories);

    }

}

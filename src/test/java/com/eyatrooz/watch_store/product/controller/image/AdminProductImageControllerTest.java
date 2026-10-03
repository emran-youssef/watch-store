package com.eyatrooz.watch_store.product.controller.image;

import com.eyatrooz.watch_store.support.IntegrationTest;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.ResultActions;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Needs MinIO running (docker compose up -d): uploads really go to the bucket
class AdminProductImageControllerTest extends IntegrationTest {

    // ---------- upload ----------

    @Test
    void upload_returns201WithImageUrl() throws Exception {
        Long productId = createProduct("Seamaster", "Omega", 5);

        uploadImage(productId)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.imageUrl", startsWith("http://localhost:9000/watch-store-images/products/" + productId + "/")));
    }

    // ---------- delete ----------

    @Test
    void delete_returns204_andRemovesTheImage() throws Exception {
        Long productId = createProduct("Seamaster", "Omega", 5);
        Long imageId = uploadImageId(productId);

        mockMvc.perform(delete("/api/admin/products/{id}/images/{imageId}", productId, imageId))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/products/{id}", productId))
                .andExpect(jsonPath("$.images", hasSize(0)));
    }

    // ---------- thumbnail in the list ----------

    @Test
    void list_thumbnailIsTheFirstUploadedImage() throws Exception {
        Long productId = createProduct("Seamaster", "Omega", 5);
        String firstUrl = uploadImageUrl(productId);
        uploadImage(productId);

        mockMvc.perform(get("/api/products"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].thumbnailUrl").value(firstUrl));
    }

    // ---------- images in the detail ----------

    @Test
    void detail_returnsAllImagesOldestFirst() throws Exception {
        Long productId = createProduct("Seamaster", "Omega", 5);
        String firstUrl = uploadImageUrl(productId);
        String secondUrl = uploadImageUrl(productId);

        mockMvc.perform(get("/api/products/{id}", productId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.images", hasSize(2)))
                .andExpect(jsonPath("$.images[0].imageUrl").value(firstUrl))
                .andExpect(jsonPath("$.images[1].imageUrl").value(secondUrl))
                .andExpect(jsonPath("$.thumbnailUrl").value(firstUrl));
    }

    // ---------- product delete with images ----------

    @Test
    void deleteProduct_withImages_returns204() throws Exception {
        Long productId = createProduct("Seamaster", "Omega", 5);
        uploadImage(productId);
        uploadImage(productId);

        mockMvc.perform(delete("/api/admin/products/{id}", productId))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/products/{id}", productId))
                .andExpect(status().isNotFound());
    }

    private ResultActions uploadImage(Long productId) throws Exception {
        var file = new MockMultipartFile("file", "watch.png", "image/png", new byte[]{1, 2, 3});
        return mockMvc.perform(multipart("/api/admin/products/{id}/images", productId).file(file));
    }

    private String uploadImageUrl(Long productId) throws Exception {
        String response = uploadImage(productId)
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();

        return JsonPath.read(response, "$.imageUrl");
    }

    private Long uploadImageId(Long productId) throws Exception {
        String response = uploadImage(productId)
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();

        return idFrom(response);
    }
}

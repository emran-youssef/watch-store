package com.eyatrooz.watch_store.product.helpers;

import com.eyatrooz.watch_store.common.error.ErrorType;
import com.eyatrooz.watch_store.common.error.exception.ApiException;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

// Builds a page request after checking the page number and size sent by the client
public final class PageRequests {

    private static final int MAX_PAGE_SIZE = 50;

    private PageRequests() {
    }

    public static PageRequest of(int page, int size, Sort sort){
        if (page < 0)
            throw new ApiException(ErrorType.VALIDATION_FAILED, "Page can't be negative");

        if (size < 1 || size > MAX_PAGE_SIZE)
            throw new ApiException(ErrorType.VALIDATION_FAILED, "Page size must be between 1 and " + MAX_PAGE_SIZE);

        return PageRequest.of(page, size, sort);
    }
}

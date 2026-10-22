package com.mhgjoker.education.system.common;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

public final class PageRequestUtils {
    public static final int DEFAULT_PAGE_SIZE = 20;
    public static final int MAX_PAGE_SIZE = 100;

    private PageRequestUtils() {
    }

    public static Pageable of(Integer pageNumber, Integer pageSize) {
        int safePageNumber = pageNumber == null ? 0 : Math.max(pageNumber, 0);
        int requestedSize = pageSize == null ? DEFAULT_PAGE_SIZE : pageSize;
        return PageRequest.of(safePageNumber, Math.min(Math.max(requestedSize, 1), MAX_PAGE_SIZE));
    }
}

package com.mhgjoker.education.system.common;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class PageRequestUtilsTests {
    @Test
    void clampsUnsafePaginationValues() {
        var pageable = PageRequestUtils.of(-5, 10_000);
        assertThat(pageable.getPageNumber()).isZero();
        assertThat(pageable.getPageSize()).isEqualTo(PageRequestUtils.MAX_PAGE_SIZE);
    }

    @Test
    void appliesDefaultsForMissingValues() {
        var pageable = PageRequestUtils.of(null, null);
        assertThat(pageable.getPageNumber()).isZero();
        assertThat(pageable.getPageSize()).isEqualTo(PageRequestUtils.DEFAULT_PAGE_SIZE);
    }
}

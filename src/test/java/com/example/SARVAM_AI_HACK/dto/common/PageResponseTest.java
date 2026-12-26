package com.example.SARVAM_AI_HACK.dto.common;

import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PageResponseTest {

    @Test
    void fromPageCopiesItemsAndMetadata() {
        Page<String> page = new PageImpl<>(List.of("a", "b"), PageRequest.of(1, 2), 5);

        PageResponse<String> response = PageResponse.from(page);

        assertEquals(List.of("a", "b"), response.items());
        assertEquals(1, response.page());
        assertEquals(2, response.size());
        assertEquals(5L, response.totalElements());
    }

    @Test
    void fromPageWithMapperTransformsItems() {
        Page<Integer> page = new PageImpl<>(List.of(10, 20), PageRequest.of(0, 10), 2);

        PageResponse<String> response = PageResponse.from(page, Object::toString);

        assertEquals(List.of("10", "20"), response.items());
        assertEquals(0, response.page());
        assertEquals(10, response.size());
        assertEquals(2L, response.totalElements());
    }
}

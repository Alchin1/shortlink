package com.alchin.shortlink.web;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PageMetaTest {
    @Test
    void onlyPublicMarketingPagesAreIndexable() {
        for (String path : new String[]{"/", "/about", "/privacy", "/terms", "/register", "/login"}) {
            assertTrue(PageMeta.of(path).indexable(), path);
        }
        for (String path : new String[]{"/dashboard", "/settings", "/links/4", "/unlock/x", "/verify-email"}) {
            assertFalse(PageMeta.of(path).indexable(), path);
        }
        assertFalse(PageMeta.UNAVAILABLE.indexable());
    }

    @Test
    void descriptionsFitSearchSnippets() {
        for (String path : new String[]{"/", "/about", "/privacy", "/terms", "/register", "/login"}) {
            int length = PageMeta.of(path).description().length();
            assertTrue(length >= 20 && length <= 160, path + " description length " + length);
        }
    }
}

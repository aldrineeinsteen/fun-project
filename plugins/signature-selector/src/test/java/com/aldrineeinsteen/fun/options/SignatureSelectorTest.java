/*
 * Copyright 2017-2026 Aldrine Einsteen
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package com.aldrineeinsteen.fun.options;

import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.awt.GraphicsEnvironment;
import java.awt.Toolkit;
import java.awt.datatransfer.DataFlavor;
import java.io.InputStream;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SignatureSelectorTest {

    private static final ZoneId ZONE = ZoneId.of("UTC");
    // 2026-12-04 is a Friday
    private static final Clock FRIDAY_18_00 = Clock.fixed(
            LocalDateTime.of(2026, 12, 4, 18, 0).atZone(ZONE).toInstant(), ZONE);

    private static Map<SignatureCategory, Set<String>> textsByCategory;

    @BeforeAll
    static void loadTexts() throws Exception {
        try (InputStream in = SignatureSelectorTest.class.getClassLoader()
                .getResourceAsStream(SignatureSelector.SIGNATURES_RESOURCE)) {
            List<Signature> all = SignatureSelector.parse(in);
            textsByCategory = all.stream().collect(Collectors.groupingBy(Signature::getCategory,
                    Collectors.mapping(Signature::getText, Collectors.toSet())));
        }
    }

    @Test
    void loadsEveryCategory() {
        SignatureSelector selector = new SignatureSelector(FRIDAY_18_00);
        for (SignatureCategory category : SignatureCategory.values()) {
            assertEquals(textsByCategory.get(category).size(), selector.getLoadedCount(category), category.name());
        }
    }

    @Test
    void professionalAndFunPicksStayInTheirCategory() {
        SignatureSelector selector = new SignatureSelector(FRIDAY_18_00);
        for (int i = 0; i < 200; i++) {
            assertTrue(textsByCategory.get(SignatureCategory.PROFESSIONAL).contains(selector.pick(SignatureCategory.PROFESSIONAL)));
            assertTrue(textsByCategory.get(SignatureCategory.FUN).contains(selector.pick(SignatureCategory.FUN)));
        }
    }

    @Test
    void templatePicksAreRenderedForTheClock() {
        SignatureSelector selector = new SignatureSelector(FRIDAY_18_00);
        Set<String> expected = textsByCategory.get(SignatureCategory.TEMPLATE).stream()
                .map(text -> SignatureTemplateRenderer.render(text, LocalDateTime.now(FRIDAY_18_00)))
                .collect(Collectors.toSet());
        for (int i = 0; i < 200; i++) {
            String picked = selector.pick(SignatureCategory.TEMPLATE);
            assertTrue(expected.contains(picked), picked);
            assertFalse(picked.contains("{"), picked);
            assertTrue(picked.contains("Friday") || picked.contains("Evening"), picked);
        }
    }

    @Test
    void randomPickCanComeFromAnyCategory() {
        SignatureSelector selector = new SignatureSelector(FRIDAY_18_00);
        for (int i = 0; i < 200; i++) {
            assertNotNull(selector.pick(null));
        }
    }

    @Test
    void dashboardListsEveryShortcut() {
        Map<String, String> data = new SignatureSelector(FRIDAY_18_00).getDashboardData();
        assertTrue(data.get("Template").endsWith("T"));
        assertTrue(data.get("Professional").endsWith("S"));
        assertTrue(data.get("Fun").endsWith("F"));
        assertTrue(data.get("Random").endsWith("R"));
        assertEquals("None", data.get("Last Selection"));
    }

    @Test
    void actionCopiesTheCategoryToTheClipboard() throws Exception {
        Assumptions.assumeFalse(GraphicsEnvironment.isHeadless(), "Clipboard needs a display");
        SignatureSelector selector = new SignatureSelector(FRIDAY_18_00);

        selector.executeAction(SignatureSelector.ACTION_PROFESSIONAL);

        String clipboard = (String) Toolkit.getDefaultToolkit().getSystemClipboard().getData(DataFlavor.stringFlavor);
        assertTrue(textsByCategory.get(SignatureCategory.PROFESSIONAL).contains(clipboard), clipboard);
        assertEquals(clipboard.length() > 30 ? clipboard.substring(0, 27) + "..." : clipboard,
                selector.getDashboardData().get("Last Selection"));
        assertTrue(selector.getDashboardData().get("Selected").startsWith("Professional"));
    }
}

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

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Checks the shipped {@code signatures.yaml}, and the parser's handling of bad entries.
 */
class SignaturesYamlTest {

    private static List<Signature> signatures;
    private static int entriesInFile;

    @BeforeAll
    static void load() throws IOException {
        try (InputStream in = SignaturesYamlTest.class.getClassLoader()
                .getResourceAsStream(SignatureSelector.SIGNATURES_RESOURCE)) {
            assertNotNull(in, "signatures.yaml must be on the classpath");
            byte[] bytes = in.readAllBytes();
            entriesInFile = new String(bytes, StandardCharsets.UTF_8).split("- signature:", -1).length - 1;
            signatures = SignatureSelector.parse(new ByteArrayInputStream(bytes));
        }
    }

    @Test
    void everyEntryHasAKnownTag() {
        assertEquals(entriesInFile, signatures.size(), "an entry was skipped: check its tag and weight");
    }

    @Test
    void everyCategoryHasSignatures() {
        for (SignatureCategory category : SignatureCategory.values()) {
            assertTrue(signatures.stream().anyMatch(s -> s.getCategory() == category), category + " is empty");
        }
    }

    @Test
    void templatesHavePlaceholdersAndRenderFully() {
        LocalDateTime[] times = {
                LocalDateTime.of(2026, 12, 7, 8, 0),
                LocalDateTime.of(2026, 12, 8, 14, 0),
                LocalDateTime.of(2026, 12, 9, 19, 0),
                LocalDateTime.of(2026, 12, 10, 23, 0)
        };
        for (Signature s : signatures) {
            if (s.getCategory() != SignatureCategory.TEMPLATE) {
                assertFalse(s.getText().contains("{"), "'" + s.getText() + "' has a placeholder but isn't a template");
                continue;
            }
            assertTrue(SignatureTemplateRenderer.hasPlaceholder(s.getText()), "'" + s.getText() + "' has no placeholder");
            for (LocalDateTime time : times) {
                String rendered = SignatureTemplateRenderer.render(s.getText(), time);
                assertFalse(rendered.contains("{") || rendered.contains("}"), "unrendered: " + rendered);
            }
        }
    }

    @Test
    void weightsArePositive() {
        signatures.forEach(s -> assertTrue(s.getWeight() > 0, s.getText() + " has weight " + s.getWeight()));
    }

    @Test
    void noDuplicateTexts() {
        Set<String> seen = new HashSet<>();
        Set<String> duplicates = signatures.stream().map(Signature::getText)
                .filter(text -> !seen.add(text)).collect(Collectors.toSet());
        assertTrue(duplicates.isEmpty(), "duplicates: " + duplicates);
    }

    @Test
    void parserSkipsBadEntries() {
        String yaml = """
                options:
                  - signature: Kind Regards
                    tag: professional
                    weight: 1
                  - signature: Old Tag
                    tag: friendly
                    weight: 1
                  - signature: Bad Weight
                    tag: fun
                    weight: lots
                  - tag: fun
                    weight: 1
                """;
        List<Signature> parsed = SignatureSelector.parse(new ByteArrayInputStream(yaml.getBytes(StandardCharsets.UTF_8)));
        assertEquals(1, parsed.size());
        assertEquals("Kind Regards", parsed.get(0).getText());
        assertEquals(SignatureCategory.PROFESSIONAL, parsed.get(0).getCategory());
    }

    @Test
    void parserHandlesMissingOptions() {
        assertTrue(SignatureSelector.parse(new ByteArrayInputStream("date: today\n".getBytes(StandardCharsets.UTF_8))).isEmpty());
    }
}

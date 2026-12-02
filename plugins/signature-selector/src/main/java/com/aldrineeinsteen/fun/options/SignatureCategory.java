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

import java.util.Locale;
import java.util.Optional;

/**
 * The buckets a signature belongs to, as given by its {@code tag} in {@code signatures.yaml}.
 */
public enum SignatureCategory {
    TEMPLATE("template", "Template"),
    PROFESSIONAL("professional", "Professional"),
    FUN("fun", "Fun");

    private final String tag;
    private final String label;

    SignatureCategory(String tag, String label) {
        this.tag = tag;
        this.label = label;
    }

    public String getTag() {
        return tag;
    }

    public String getLabel() {
        return label;
    }

    /**
     * @return the category for a YAML tag, ignoring case and surrounding spaces; empty if the tag is unknown
     */
    public static Optional<SignatureCategory> fromTag(String tag) {
        if (tag == null) {
            return Optional.empty();
        }
        String normalised = tag.trim().toLowerCase(Locale.ROOT);
        for (SignatureCategory category : values()) {
            if (category.tag.equals(normalised)) {
                return Optional.of(category);
            }
        }
        return Optional.empty();
    }
}

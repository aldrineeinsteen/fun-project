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

import java.util.Objects;

public class Signature {
    private final String text;
    private final SignatureCategory category;
    private final double weight;

    public Signature(String text, SignatureCategory category, double weight) {
        this.text = Objects.requireNonNull(text, "text");
        this.category = Objects.requireNonNull(category, "category");
        this.weight = weight;
    }

    public String getText() {
        return text;
    }

    public SignatureCategory getCategory() {
        return category;
    }

    public double getWeight() {
        return weight;
    }
}

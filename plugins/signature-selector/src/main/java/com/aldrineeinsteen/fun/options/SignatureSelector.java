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

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.yaml.snakeyaml.Yaml;

import java.awt.HeadlessException;
import java.awt.Toolkit;
import java.awt.datatransfer.StringSelection;
import java.io.InputStream;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;

/**
 * Copies a weighted random signature to the clipboard, from one category (template, professional, fun) or from all
 * of them. Template signatures have their placeholders filled from the current time (see
 * {@link SignatureTemplateRenderer}).
 */
public class SignatureSelector extends PluginTemplate {
    static final String SIGNATURES_RESOURCE = "signatures.yaml";

    static final String ACTION_TEMPLATE = "getTemplateSignature";
    static final String ACTION_PROFESSIONAL = "getProfessionalSignature";
    static final String ACTION_FUN = "getFunSignature";
    static final String ACTION_RANDOM = "getRandomSignature";

    private static final Logger logger = LoggerFactory.getLogger(SignatureSelector.class);

    private final Clock clock;
    private final Random random = new Random();
    private final Map<SignatureCategory, List<Signature>> weightedByCategory = new EnumMap<>(SignatureCategory.class);
    private final List<Signature> weightedAll = new ArrayList<>();
    private final Map<SignatureCategory, Integer> loadedCounts = new EnumMap<>(SignatureCategory.class);

    private volatile String lastSelectedSignature = null;
    private volatile String lastSelectedLabel = null;
    private volatile long lastSelectionTime = 0;

    public SignatureSelector() {
        this(Clock.systemDefaultZone());
    }

    SignatureSelector(Clock clock) {
        this.clock = clock;
        for (SignatureCategory category : SignatureCategory.values()) {
            weightedByCategory.put(category, new ArrayList<>());
            loadedCounts.put(category, 0);
        }
        loadSignatures();
        logger.info("Plugin: '{}' initialised successfully", SignatureSelector.class.getSimpleName());
    }

    private void loadSignatures() {
        try (InputStream signatureFile = getClass().getClassLoader().getResourceAsStream(SIGNATURES_RESOURCE)) {
            if (signatureFile == null) {
                logger.error("Cannot find '{}' file", SIGNATURES_RESOURCE);
                return;
            }
            for (Signature signature : parse(signatureFile)) {
                int copies = (int) (signature.getWeight() * 10);
                if (copies <= 0) {
                    logger.warn("Ignoring signature '{}' with non-positive weight {}", signature.getText(), signature.getWeight());
                    continue;
                }
                List<Signature> weighted = Collections.nCopies(copies, signature);
                weightedByCategory.get(signature.getCategory()).addAll(weighted);
                weightedAll.addAll(weighted);
                loadedCounts.merge(signature.getCategory(), 1, Integer::sum);
            }
            logger.info("Signatures loaded: {}", loadedCounts);
        } catch (Exception e) {
            logger.error("Error loading signatures: ", e);
        }
    }

    /**
     * Parses a signatures YAML document. Entries with a missing text, an unknown tag or an unreadable weight are
     * logged and skipped.
     */
    static List<Signature> parse(InputStream yamlStream) {
        Object loaded = new Yaml().load(yamlStream);
        if (!(loaded instanceof Map<?, ?> yamlData) || !(yamlData.get("options") instanceof List<?> options)) {
            logger.error("Signature options are not properly configured");
            return List.of();
        }

        List<Signature> signatures = new ArrayList<>();
        for (Object option : options) {
            if (!(option instanceof Map<?, ?> map)) {
                logger.error("Ignoring malformed signature entry: {}", option);
                continue;
            }
            Object text = map.get("signature");
            Object tag = map.get("tag");
            Object weight = map.get("weight");
            if (text == null || text.toString().isBlank()) {
                logger.error("Ignoring signature entry without text: {}", map);
                continue;
            }
            Optional<SignatureCategory> category = SignatureCategory.fromTag(tag == null ? null : tag.toString());
            if (category.isEmpty()) {
                logger.error("Ignoring signature '{}' with unknown tag '{}'", text, tag);
                continue;
            }
            double parsedWeight;
            try {
                parsedWeight = Double.parseDouble(String.valueOf(weight));
            } catch (NumberFormatException e) {
                logger.error("Ignoring signature '{}' with invalid weight '{}'", text, weight);
                continue;
            }
            Signature signature = new Signature(text.toString(), category.get(), parsedWeight);
            warnOnPlaceholderMismatch(signature);
            signatures.add(signature);
        }
        return signatures;
    }

    private static void warnOnPlaceholderMismatch(Signature signature) {
        boolean hasPlaceholder = SignatureTemplateRenderer.hasPlaceholder(signature.getText());
        if (signature.getCategory() == SignatureCategory.TEMPLATE && !hasPlaceholder) {
            logger.warn("Template signature '{}' has no placeholder", signature.getText());
        } else if (signature.getCategory() != SignatureCategory.TEMPLATE && signature.getText().contains("{")) {
            logger.warn("Signature '{}' looks like a template but is tagged '{}'; it will be copied as-is",
                    signature.getText(), signature.getCategory().getTag());
        }
    }

    /**
     * Picks a signature from one category, renders it, and copies it to the clipboard.
     *
     * @return the copied text, or null if the category is empty
     */
    public String getSignature(SignatureCategory category) {
        return copySelection(pick(category), category.getLabel());
    }

    /**
     * Picks a signature from all categories, renders it, and copies it to the clipboard.
     *
     * @return the copied text, or null if nothing is loaded
     */
    public String getRandomSignature() {
        return copySelection(pick(null), "Random");
    }

    /**
     * Picks and renders a signature without touching the clipboard.
     *
     * @param category the category to pick from, or null for all categories
     * @return the rendered text, or null if there is nothing to pick from
     */
    String pick(SignatureCategory category) {
        List<Signature> pool = category == null ? weightedAll : weightedByCategory.get(category);
        if (pool.isEmpty()) {
            logger.error("No signatures loaded for {}", category == null ? "any category" : category.getTag());
            return null;
        }
        Signature signature = pool.get(random.nextInt(pool.size()));
        return SignatureTemplateRenderer.render(signature.getText(), LocalDateTime.now(clock));
    }

    private String copySelection(String text, String label) {
        if (text == null) {
            return null;
        }
        try {
            Toolkit.getDefaultToolkit().getSystemClipboard().setContents(new StringSelection(text), null);
        } catch (HeadlessException | IllegalStateException e) {
            logger.error("Could not copy signature to the clipboard: {}", e.getMessage());
            return null;
        }
        lastSelectedSignature = text;
        lastSelectedLabel = label;
        lastSelectionTime = clock.millis();
        logger.info("{} signature selected and copied into the clipboard: {}", label, text);
        return text;
    }

    int getLoadedCount(SignatureCategory category) {
        return loadedCounts.get(category);
    }

    @Override
    public void executeAction(String actionName) {
        switch (actionName == null ? "" : actionName) {
            case ACTION_TEMPLATE -> getSignature(SignatureCategory.TEMPLATE);
            case ACTION_PROFESSIONAL -> getSignature(SignatureCategory.PROFESSIONAL);
            case ACTION_FUN -> getSignature(SignatureCategory.FUN);
            case ACTION_RANDOM -> getRandomSignature();
            default -> logger.error("Unrecognized action: {}", actionName);
        }
    }

    /**
     * Get dashboard data for display
     */
    @Override
    public Map<String, String> getDashboardData() {
        Map<String, String> data = new LinkedHashMap<>();

        // The working shortcut is Ctrl+Opt+Shift+<key> on macOS, Ctrl+Shift+Alt+<key> elsewhere
        String os = System.getProperty("os.name").toLowerCase();
        String prefix = os.contains("mac") ? "Ctrl+Opt+Shift+" : "Ctrl+Shift+Alt+";

        data.put("Status", started.get() ? "\u001B[32m✓ Enabled\u001B[0m" : "\u001B[31m✗ Disabled\u001B[0m");
        data.put("Template", prefix + "T");
        data.put("Professional", prefix + "S");
        data.put("Fun", prefix + "F");
        data.put("Random", prefix + "R");
        data.put("Loaded", String.format("%d T / %d P / %d F",
                getLoadedCount(SignatureCategory.TEMPLATE),
                getLoadedCount(SignatureCategory.PROFESSIONAL),
                getLoadedCount(SignatureCategory.FUN)));

        String selected = lastSelectedSignature;
        if (selected != null) {
            data.put("Last Selection", selected.length() > 30 ? selected.substring(0, 27) + "..." : selected);

            long secondsAgo = (clock.millis() - lastSelectionTime) / 1000;
            String ago;
            if (secondsAgo < 60) {
                ago = secondsAgo + "s ago";
            } else if (secondsAgo < 3600) {
                ago = (secondsAgo / 60) + "m ago";
            } else {
                ago = (secondsAgo / 3600) + "h ago";
            }
            data.put("Selected", lastSelectedLabel + ", " + ago);
        } else {
            data.put("Last Selection", "None");
        }

        return data;
    }
}

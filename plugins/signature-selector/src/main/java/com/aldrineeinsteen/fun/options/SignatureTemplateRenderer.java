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

import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.TextStyle;
import java.util.Locale;

/**
 * Fills the placeholders of a template signature from a point in time.
 * <ul>
 *     <li>{@code {timeOfDay}}: Morning (05:00–11:59), Afternoon (12:00–16:59), Evening (17:00–20:59),
 *     Night (21:00–04:59)</li>
 *     <li>{@code {dayOfWeek}}: Monday … Sunday</li>
 * </ul>
 */
public final class SignatureTemplateRenderer {

    public static final String TIME_OF_DAY = "{timeOfDay}";
    public static final String DAY_OF_WEEK = "{dayOfWeek}";

    private static final LocalTime MORNING_START = LocalTime.of(5, 0);
    private static final LocalTime AFTERNOON_START = LocalTime.of(12, 0);
    private static final LocalTime EVENING_START = LocalTime.of(17, 0);
    private static final LocalTime NIGHT_START = LocalTime.of(21, 0);

    private SignatureTemplateRenderer() {
    }

    public static boolean hasPlaceholder(String text) {
        return text != null && (text.contains(TIME_OF_DAY) || text.contains(DAY_OF_WEEK));
    }

    public static String render(String text, LocalDateTime now) {
        if (!hasPlaceholder(text)) {
            return text;
        }
        return text
                .replace(TIME_OF_DAY, timeOfDay(now.toLocalTime()))
                .replace(DAY_OF_WEEK, now.getDayOfWeek().getDisplayName(TextStyle.FULL, Locale.ENGLISH));
    }

    static String timeOfDay(LocalTime time) {
        if (time.isBefore(MORNING_START) || !time.isBefore(NIGHT_START)) {
            return "Night";
        }
        if (time.isBefore(AFTERNOON_START)) {
            return "Morning";
        }
        if (time.isBefore(EVENING_START)) {
            return "Afternoon";
        }
        return "Evening";
    }
}

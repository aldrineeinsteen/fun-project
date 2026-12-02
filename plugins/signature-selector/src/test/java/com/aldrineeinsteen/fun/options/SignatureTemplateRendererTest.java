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

import org.junit.jupiter.api.Test;

import java.time.DayOfWeek;
import java.time.LocalDateTime;
import java.time.LocalTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SignatureTemplateRendererTest {

    // 2026-12-04 is a Friday
    private static final LocalDateTime FRIDAY_18_00 = LocalDateTime.of(2026, 12, 4, 18, 0);

    @Test
    void timeOfDayBoundaries() {
        String[][] cases = {
                {"00:00", "Night"}, {"04:59", "Night"},
                {"05:00", "Morning"}, {"11:59", "Morning"},
                {"12:00", "Afternoon"}, {"16:59", "Afternoon"},
                {"17:00", "Evening"}, {"20:59", "Evening"},
                {"21:00", "Night"}, {"23:59", "Night"}
        };
        for (String[] c : cases) {
            assertEquals(c[1], SignatureTemplateRenderer.timeOfDay(LocalTime.parse(c[0])), c[0]);
        }
    }

    @Test
    void rendersTimeOfDay() {
        assertEquals("Have a Lovely Evening", SignatureTemplateRenderer.render("Have a Lovely {timeOfDay}", FRIDAY_18_00));
    }

    @Test
    void rendersDayOfWeek() {
        assertEquals(DayOfWeek.FRIDAY, FRIDAY_18_00.getDayOfWeek());
        assertEquals("Happy Friday", SignatureTemplateRenderer.render("Happy {dayOfWeek}", FRIDAY_18_00));
    }

    @Test
    void rendersBothPlaceholders() {
        assertEquals("Enjoy Your Friday Evening",
                SignatureTemplateRenderer.render("Enjoy Your {dayOfWeek} {timeOfDay}", FRIDAY_18_00));
    }

    @Test
    void leavesTextWithoutPlaceholdersUnchanged() {
        assertEquals("Kind Regards", SignatureTemplateRenderer.render("Kind Regards", FRIDAY_18_00));
        assertEquals("{unknown}", SignatureTemplateRenderer.render("{unknown}", FRIDAY_18_00));
    }

    @Test
    void detectsPlaceholders() {
        assertTrue(SignatureTemplateRenderer.hasPlaceholder("Happy {dayOfWeek}"));
        assertTrue(SignatureTemplateRenderer.hasPlaceholder("Good {timeOfDay}"));
        assertFalse(SignatureTemplateRenderer.hasPlaceholder("Cheers"));
        assertFalse(SignatureTemplateRenderer.hasPlaceholder(null));
    }
}

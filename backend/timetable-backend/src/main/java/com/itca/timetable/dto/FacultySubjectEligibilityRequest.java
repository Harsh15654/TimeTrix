package com.itca.timetable.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.util.List;

/** Body of PUT /api/faculty/{id}/subject-eligibility. Replaces the whole eligibility list. */
public record FacultySubjectEligibilityRequest(
        @NotNull(message = "items is required") List<@Valid Item> items) {

    /** canTeachTheory / canTeachPractical default to true when omitted. */
    public record Item(
            @NotNull(message = "subjectId is required") Long subjectId,
            Boolean canTeachTheory,
            Boolean canTeachPractical) {

        public boolean theory() {
            return canTeachTheory == null || canTeachTheory;
        }

        public boolean practical() {
            return canTeachPractical == null || canTeachPractical;
        }
    }
}

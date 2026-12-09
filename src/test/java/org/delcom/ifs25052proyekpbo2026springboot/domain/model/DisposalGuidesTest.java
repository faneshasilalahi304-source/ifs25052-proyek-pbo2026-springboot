package org.delcom.ifs25052proyekpbo2026springboot.domain.model;

import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.WasteCategory;
import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.WasteSubCategory;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class DisposalGuidesTest {

    @Test
    void everyCategoryAndSubCategoryHasCompleteGuideAndB3HasWarnings() {
        assertFalse(DisposalGuides.localRuleNote().isBlank());

        for (WasteCategory category : WasteCategory.values()) {
            DisposalGuide guide = DisposalGuides.forCategory(category);
            assertNotNull(guide);
            assertFalse(guide.binColorName().isBlank());
            assertFalse(guide.preparationSteps().isEmpty());
            assertFalse(guide.disposalSteps().isEmpty());
            assertFalse(guide.dropOffHint().isBlank());
            if (category == WasteCategory.B3) {
                assertFalse(guide.warnings().isEmpty());
            }
            assertEquals(guide, DisposalGuides.forItem(category, null));
        }

        for (WasteSubCategory sub : WasteSubCategory.values()) {
            DisposalGuide guide = DisposalGuides.forSubCategory(sub);
            assertNotNull(guide);
            assertFalse(guide.binColorName().isBlank());
            assertFalse(guide.preparationSteps().isEmpty());
            assertFalse(guide.disposalSteps().isEmpty());
            assertFalse(guide.dropOffHint().isBlank());
            if (sub.parent() == WasteCategory.B3) {
                assertFalse(guide.warnings().isEmpty(), "B3 sub-category harus memiliki peringatan: " + sub);
            }
            assertEquals(guide, DisposalGuides.forItem(sub.parent(), sub));
        }
    }
}

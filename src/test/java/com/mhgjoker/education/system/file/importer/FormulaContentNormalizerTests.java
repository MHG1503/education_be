package com.mhgjoker.education.system.file.importer;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class FormulaContentNormalizerTests {

    @Test
    void preservesPlainTextAndExistingDelimiters() {
        assertEquals("Nội dung lịch sử", FormulaContentNormalizer.normalize(" Nội dung lịch sử "));
        assertEquals("Công thức $x^2$", FormulaContentNormalizer.normalize("Công thức $x^2$"));
    }

    @Test
    void convertsExplicitExcelFormulaPrefixes() {
        assertEquals("$$\\frac{a}{b}$$", FormulaContentNormalizer.normalize("latex: \\frac{a}{b}"));
        assertEquals("$$\\ce{2H2 + O2 -> 2H2O}$$",
                FormulaContentNormalizer.normalize("chem: 2H2 + O2 -> 2H2O"));
        assertEquals("$$\\sqrt{x}$$", FormulaContentNormalizer.normalize("\\sqrt{x}"));
    }
}

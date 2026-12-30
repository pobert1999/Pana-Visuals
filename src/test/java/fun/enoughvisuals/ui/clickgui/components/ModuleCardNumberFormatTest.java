package fun.enoughvisuals.ui.clickgui.components;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

final class ModuleCardNumberFormatTest {

    @Test
    void clickGuiPreservesQuarterStepValues() {
        assertEquals("2.25", ModuleCard.format(2.25, 0.25));
    }

    @Test
    void clickGuiPreservesThousandthStepValues() {
        assertEquals("0.065", ModuleCard.format(0.065, 0.001));
    }

    @Test
    void integerStepsRemainIntegerFormatted() {
        assertEquals("12", ModuleCard.format(12.0, 1.0));
    }
}

package fun.enoughvisuals.ui.screen;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

final class ContainerScreenHintLayoutTest {

    @Test
    void centersHintUnderTheCurrentContainer() {
        assertEquals(80, ContainerScreenStyle.centeredHintX(320, 60, 200, 160));
        assertEquals(204, ContainerScreenStyle.boundedHintY(240, 30, 170, 10));
    }

    @Test
    void clampsWideHintToTheVisibleScreen() {
        assertEquals(0, ContainerScreenStyle.centeredHintX(180, 20, 140, 220));
    }

    @Test
    void clampsHintVerticallyWhenContainerTouchesTheScreenBottom() {
        assertEquals(228, ContainerScreenStyle.boundedHintY(240, 100, 140, 10));
        assertEquals(0, ContainerScreenStyle.boundedHintY(8, 4, 10, 12));
    }
}

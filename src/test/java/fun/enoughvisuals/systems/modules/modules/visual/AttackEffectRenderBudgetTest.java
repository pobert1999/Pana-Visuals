package fun.enoughvisuals.systems.modules.modules.visual;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertTrue;

final class AttackEffectRenderBudgetTest {

    @Test
    void frameGeometryCapacityMatchesTheLargestTorusEffect() throws Exception {
        String source = Files.readString(Path.of(
                "src/main/java/fun/enoughvisuals/systems/modules/modules/visual/AttackEffect.java"));

        assertTrue(source.contains("MAX_VERTICES_PER_EFFECT = 696"));
        assertTrue(source.contains("new ArrayList<>(EFFECTS.size() * MAX_VERTICES_PER_EFFECT)"));
        assertTrue(source.contains("int segments = 80"));
        assertTrue(source.contains("int sparkCount = 14"));
    }
}

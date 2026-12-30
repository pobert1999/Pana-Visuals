package fun.enoughvisuals.utils.render;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class ShaderEspRendererBudgetTest {

    @Test
    void worldAuraGeometryHasAFixedPerFrameTargetBudget() throws Exception {
        String source = Files.readString(Path.of(
                "src/main/java/fun/enoughvisuals/utils/render/ShaderEspRenderer.java"));

        assertTrue(source.contains("MAX_AURA_TARGETS = 32"));
        assertTrue(source.contains("MAX_GLOW_VERTICES_PER_TARGET = 160"));
        assertTrue(source.contains("new ArrayList<>(\n                MAX_AURA_TARGETS * MAX_GLOW_VERTICES_PER_TARGET)"));
        assertTrue(source.contains("new ArrayList<>(MAX_AURA_TARGETS * 12)"));
        assertTrue(source.contains("if (++processedTargets >= MAX_AURA_TARGETS)"));
        assertFalse(source.contains("new ArrayList<>(entities.size() * 48)"));
    }

    @Test
    void billboardBasisIsComputedOnceAndReusedForEveryParticle() throws Exception {
        String source = Files.readString(Path.of(
                "src/main/java/fun/enoughvisuals/utils/render/ShaderEspRenderer.java"));
        int billboardStart = source.indexOf("private static void appendBillboard(");
        int basisStart = source.indexOf("private static BillboardBasis billboardBasis(", billboardStart);
        int gradientStart = source.indexOf("private static int gradientColor(", basisStart);

        assertTrue(billboardStart >= 0 && basisStart > billboardStart && gradientStart > basisStart);
        String billboard = source.substring(billboardStart, basisStart);
        String basis = source.substring(basisStart, gradientStart);

        assertFalse(billboard.contains("new Vector3f"));
        assertFalse(billboard.contains(".rotate("));
        assertEquals(2, occurrences(basis, "new Vector3f("));
        assertEquals(2, occurrences(basis, ".rotate(rotation)"));
    }

    private static int occurrences(String source, String needle) {
        int count = 0;
        int offset = 0;
        while ((offset = source.indexOf(needle, offset)) >= 0) {
            count++;
            offset += needle.length();
        }
        return count;
    }
}

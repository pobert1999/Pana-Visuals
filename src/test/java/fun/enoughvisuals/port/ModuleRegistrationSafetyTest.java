package fun.enoughvisuals.port;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Prevents annotated modules from appearing in ClickGUI without being
 * instantiated by the central module registry.
 */
final class ModuleRegistrationSafetyTest {
    private static final Path MODULE_ROOT = Path.of(
            "src/main/java/fun/enoughvisuals/systems/modules/modules");
    private static final Path CORE = Path.of("src/main/java/fun/enoughvisuals/EnoughCore.java");
    private static final Pattern MODULE_TYPE = Pattern.compile(
            "\\bclass\\s+(\\w+)\\s+extends\\s+[\\w.]+");

    @Test
    void everyAnnotatedModuleIsRegisteredByEnoughCore() throws IOException {
        String core = Files.readString(CORE);
        List<String> missing = new ArrayList<>();

        try (Stream<Path> files = Files.walk(MODULE_ROOT)) {
            for (Path file : files.filter(path -> path.toString().endsWith(".java")).toList()) {
                String source = Files.readString(file);
                if (!source.contains("@Register")) continue;

                Matcher type = MODULE_TYPE.matcher(source);
                if (!type.find()) continue;
                String className = type.group(1);
                if (!core.contains("new " + className + "(")) {
                    missing.add(file + " -> " + className);
                }
            }
        }

        assertTrue(missing.isEmpty(),
                "Annotated module classes are not instantiated by EnoughCore: " + missing);
    }
}

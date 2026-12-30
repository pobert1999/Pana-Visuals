package fun.enoughvisuals.systems.modules.settings;

import org.junit.jupiter.api.Test;

import java.util.LinkedHashSet;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

final class SelectSettingValidationTest {

    @Test
    void constructorFiltersDefaultsToAvailableOptions() {
        SelectSetting setting = new SelectSetting(
                "Targets", "targets", "Allowed targets",
                new LinkedHashSet<>(List.of("players", "legacy", "self")),
                "players", "self", "mobs");

        assertEquals(new LinkedHashSet<>(List.of("players", "self")), setting.get());
    }

    @Test
    void configValuesAreFilteredAndKeepTheirDeclaredOrder() {
        SelectSetting setting = new SelectSetting(
                "Targets", "targets", "Allowed targets",
                new LinkedHashSet<>(List.of("players")),
                "players", "self", "mobs");

        setting.deserialize("mobs,removed,self,players");

        assertEquals(new LinkedHashSet<>(List.of("mobs", "self", "players")), setting.get());
        assertFalse(setting.get().contains("removed"));
    }

    @Test
    void nullSelectionRestoresAnEmptyValidSet() {
        SelectSetting setting = new SelectSetting(
                "Targets", "targets", "Allowed targets",
                new LinkedHashSet<>(List.of("players")), "players", "self");

        setting.set(null);

        assertEquals(new LinkedHashSet<>(), setting.get());
    }

    @Test
    void emptyOptionsCannotRetainDefaultSelections() {
        SelectSetting setting = new SelectSetting(
                "Targets", "targets", "Allowed targets",
                new LinkedHashSet<>(List.of("players")));

        assertEquals(new LinkedHashSet<>(), setting.get());
        assertEquals(0, setting.getOptions().size());
    }
}

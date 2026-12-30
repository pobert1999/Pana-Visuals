package fun.enoughvisuals.systems.modules.settings;

import org.junit.jupiter.api.Test;

import java.util.LinkedHashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

final class SelectSettingValidationTest {

    @Test
    void constructorFiltersDefaultsToAvailableOptions() {
        SelectSetting setting = new SelectSetting(
                "Targets", "targets", "Allowed targets",
                new LinkedHashSet<>(Set.of("players", "legacy", "self")),
                "players", "self", "mobs");

        assertEquals(new LinkedHashSet<>(Set.of("players", "self")), setting.get());
    }

    @Test
    void configValuesAreFilteredAndKeepTheirDeclaredOrder() {
        SelectSetting setting = new SelectSetting(
                "Targets", "targets", "Allowed targets",
                new LinkedHashSet<>(Set.of("players")),
                "players", "self", "mobs");

        setting.deserialize("mobs,removed,self,players");

        assertEquals(new LinkedHashSet<>(Set.of("mobs", "self", "players")), setting.get());
        assertFalse(setting.get().contains("removed"));
    }

    @Test
    void nullSelectionRestoresAnEmptyValidSet() {
        SelectSetting setting = new SelectSetting(
                "Targets", "targets", "Allowed targets",
                new LinkedHashSet<>(Set.of("players")), "players", "self");

        setting.set(null);

        assertEquals(Set.of(), setting.get());
    }

    @Test
    void emptyOptionsCannotRetainDefaultSelections() {
        SelectSetting setting = new SelectSetting(
                "Targets", "targets", "Allowed targets",
                new LinkedHashSet<>(Set.of("players")));

        assertEquals(Set.of(), setting.get());
        assertEquals(0, setting.getOptions().size());
    }
}

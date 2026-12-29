package fun.enoughvisuals.systems.cosmetic;

import java.lang.reflect.Method;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;

/** Client-side boundary to the embedded cosmetic runtime. */
public final class CosmeticBridge {
    private static final String BRIDGE = "fun.wounsee.cosmetic.bridge.EnoughCosmeticBridge";

    private CosmeticBridge() {}

    public static boolean available() {
        try {
            Class.forName(BRIDGE, false, CosmeticBridge.class.getClassLoader());
            return true;
        } catch (ClassNotFoundException | LinkageError ignored) {
            return false;
        }
    }

    public static Path avatarsDirectory() {
        return available() ? invoke("avatarsDirectory", Path.class) : null;
    }

    public static Path equippedAvatar() {
        return available() ? invoke("equippedAvatar", Path.class) : null;
    }

    public static void equip(Path avatar) {
        if (available()) invokeVoid("equip", new Class<?>[]{Path.class}, avatar);
    }

    public static void equip(List<Path> avatars) {
        if (available()) invokeVoid("equipComposite", new Class<?>[]{List.class}, avatars);
    }

    public static void equipRemote(UUID player, List<Path> avatars) {
        if (!available()) return;
        invokeVoid("equipRemote", new Class<?>[]{UUID.class, List.class}, player, avatars);
    }

    public static void equipPreview(UUID player, List<Path> avatars) {
        // The 26.3 build intentionally omits the legacy 1.21.4 cosmetic runtime.
        // Cosmetic previews must degrade gracefully instead of crashing ClickGUI.
        if (!available()) return;
        if (!invokeOptionalVoid("equipPreview", new Class<?>[]{UUID.class, List.class}, player, avatars)) {
            equipRemote(player, avatars);
        }
    }

    public static void bindPreviewEntity(UUID player, Object entity) {
        if (available()) invokeOptionalVoid("bindPreviewEntity", new Class<?>[]{UUID.class, Object.class}, player, entity);
    }

    public static void unbindPreviewEntity(UUID player, Object entity) {
        if (available()) invokeOptionalVoid("unbindPreviewEntity", new Class<?>[]{UUID.class, Object.class}, player, entity);
    }

    public static void setPreviewAlpha(float alpha) {
        if (available()) invokeOptionalVoid("setPreviewAlpha", new Class<?>[]{float.class}, alpha);
    }

    public static void setPreviewHideVanillaModel(boolean hide) {
        if (available()) invokeOptionalVoid("setPreviewHideVanillaModel", new Class<?>[]{boolean.class}, hide);
    }

    public static void drawPreviewEntity(Object graphics, Object entity, float x, float y,
                                         float scale, float pitch, float yaw) {
        drawPreviewEntity(graphics, entity, x, y, scale, pitch, yaw, false);
    }

    public static void drawPreviewEntity(Object graphics, Object entity, float x, float y,
                                         float scale, float pitch, float yaw, boolean lockHeadToBody) {
        if (!available()) return;
        boolean drawn = invokeOptionalVoid("drawPreviewEntity",
                new Class<?>[]{Object.class, Object.class, float.class, float.class, float.class,
                        float.class, float.class, boolean.class},
                graphics, entity, x, y, scale, pitch, yaw, lockHeadToBody);
        if (drawn) return;
        invokeOptionalVoid("drawPreviewEntity",
                new Class<?>[]{Object.class, Object.class, float.class, float.class, float.class, float.class, float.class},
                graphics, entity, x, y, scale, pitch, yaw);
    }

    public static boolean previewReady(UUID player) {
        if (!available()) return false;
        return invokeOptional("previewReady", Boolean.class,
                new Class<?>[]{UUID.class}, player).orElse(false);
    }

    /** True only when the embedded runtime can actually draw its current base avatar. */
    public static boolean hasRenderReadyAvatar(Object renderState) {
        if (!available()) return false;
        return invokeOptional("hasRenderReadyAvatar", Boolean.class,
                new Class<?>[]{Object.class}, renderState).orElse(false);
    }

    public static void clearRemote(UUID player) {
        if (!available()) return;
        invokeVoid("clearRemote", new Class<?>[]{UUID.class}, player);
    }

    public static void reload() {
        if (!available()) return;
        invokeVoid("reload", new Class<?>[0]);
    }

    public static void unequip() {
        if (!available()) return;
        invokeVoid("unequip", new Class<?>[0]);
    }

    private static <T> T invoke(String name, Class<T> result) {
        try {
            Object value = Class.forName(BRIDGE).getMethod(name).invoke(null);
            return result.cast(value);
        } catch (ClassNotFoundException | LinkageError ignored) {
            return null;
        } catch (ReflectiveOperationException ignored) {
            return null;
        }
    }

    private static void invokeVoid(String name, Class<?>[] parameterTypes, Object... args) {
        try {
            Method method = Class.forName(BRIDGE).getMethod(name, parameterTypes);
            method.invoke(null, args);
        } catch (ClassNotFoundException | LinkageError ignored) {
            // The optional cosmetic runtime is not included in the 26.3 build.
        } catch (ReflectiveOperationException ignored) {
            // Missing cosmetic methods must never crash GUI teardown.
        }
    }

    private static boolean invokeOptionalVoid(String name, Class<?>[] parameterTypes, Object... args) {
        try {
            Method method = Class.forName(BRIDGE).getMethod(name, parameterTypes);
            method.invoke(null, args);
            return true;
        } catch (NoSuchMethodException ignored) {
            return false;
        } catch (ClassNotFoundException ignored) {
            return false;
        } catch (ClassNotFoundException | LinkageError ignored) {
            return false;
        } catch (ReflectiveOperationException ignored) {
            return false;
        }
    }

    private static <T> java.util.Optional<T> invokeOptional(
            String name, Class<T> result, Class<?>[] parameterTypes, Object... args) {
        try {
            Object value = Class.forName(BRIDGE).getMethod(name, parameterTypes).invoke(null, args);
            return java.util.Optional.ofNullable(result.cast(value));
        } catch (NoSuchMethodException ignored) {
            return java.util.Optional.empty();
        } catch (ClassNotFoundException ignored) {
            return java.util.Optional.empty();
        } catch (ClassNotFoundException | LinkageError ignored) {
            return java.util.Optional.empty();
        } catch (ReflectiveOperationException ignored) {
            return java.util.Optional.empty();
        }
    }
}

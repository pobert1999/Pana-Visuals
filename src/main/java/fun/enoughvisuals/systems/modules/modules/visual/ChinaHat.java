package fun.enoughvisuals.systems.modules.modules.visual;

import com.mojang.blaze3d.vertex.PoseStack;
import fun.enoughvisuals.systems.modules.Module;
import fun.enoughvisuals.systems.modules.api.Category;
import fun.enoughvisuals.systems.modules.api.Register;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Register(name = "ChinaHat", id = "china_hat", description = "Шляпа мелстроя", category = Category.VISUAL)
public final class ChinaHat extends Module {
    private static final Logger LOGGER = LoggerFactory.getLogger("EnoughVisuals/ChinaHat");
    private static ChinaHat instance;
    private static boolean renderFailureLogged;

    private final fun.enoughvisuals.port.ChinaHat renderer = new fun.enoughvisuals.port.ChinaHat();

    public ChinaHat() {
        instance = this;
        fun.enoughvisuals.port.VisualPortRegistry.chinaHat = renderer;
    }

    @Override
    protected void onEnable() {
        renderer.enabled = true;
        renderer.onEnable();
    }

    @Override
    protected void onDisable() {
        renderer.onDisable();
        renderer.enabled = false;
    }

    public static void disableAfterRenderFailure(Throwable error) {
        if (!renderFailureLogged) {
            renderFailureLogged = true;
            LOGGER.error("China Hat deferred geometry failed; disabling the module to protect the world render", error);
        }
        ChinaHat module = instance;
        if (module != null && module.isEnabled()) module.disableSilent();
    }

    public static void renderForPlayer(AvatarRenderState state, PlayerModel model,
                                       PoseStack matrices, SubmitNodeCollector buffers, int light) {
        ChinaHat module = instance;
        if (module == null || !module.isEnabled() || state == null || model == null
                || matrices == null || buffers == null) {
            return;
        }

        try {
            fun.enoughvisuals.port.ChinaHat.renderForPlayer(state, model, matrices, buffers, light);
        } catch (RuntimeException | LinkageError error) {
            disableAfterRenderFailure(error);
        }
    }
}

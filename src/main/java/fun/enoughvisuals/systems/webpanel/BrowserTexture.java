package fun.enoughvisuals.systems.webpanel;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuSampler;
import com.mojang.renderpearl.api.textures.GpuTexture;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import net.dimaskama.mcef.api.MCEFBrowser;
import net.minecraft.client.renderer.texture.AbstractTexture;

/**
 * Exposes MCEF Modern's live GPU texture through Minecraft's texture manager.
 *
 * <p>The browser owns and recreates its GPU allocation as frames/resolutions
 * change. This adapter therefore forwards texture/view lookups and deliberately
 * does not release those resources when TextureManager drops the identifier;
 * {@link MCEFBrowser#close()} remains the single owner of cleanup.</p>
 */
final class BrowserTexture extends AbstractTexture {
    private final MCEFBrowser browser;
    private final GpuSampler linearClampSampler;

    BrowserTexture(MCEFBrowser browser) {
        this.browser = browser;
        this.linearClampSampler = RenderSystem.getSamplerCache()
                .getClampToEdge(FilterMode.LINEAR);
    }

    @Override
    public GpuTexture getTexture() {
        GpuTexture current = browser.getTexture();
        if (current == null) {
            throw new IllegalStateException("MCEF Modern browser texture is not ready");
        }
        return current;
    }

    @Override
    public GpuTextureView getTextureView() {
        GpuTextureView current = browser.getTextureView();
        if (current == null) {
            throw new IllegalStateException("MCEF Modern browser texture view is not ready");
        }
        return current;
    }

    @Override
    public GpuSampler getSampler() {
        return linearClampSampler;
    }

    @Override
    public void close() {
        // The MCEF browser owns its live texture and texture view.
    }
}

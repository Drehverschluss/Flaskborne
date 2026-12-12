package com.drehverschluss.flaskborne.hud;

import com.drehverschluss.flaskborne.Constants;
import com.drehverschluss.flaskborne.flask.Flasks;
import com.mojang.blaze3d.platform.NativeImage;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/**
 * Grey versions of item icons for the flask HUD. Vanilla's GUI shaders can only multiply a colour, so they can darken an
 * item but not take its colour out. For an item whose model is one untinted sprite (every flask model, like any
 * {@code item/generated} model with one layer) the PNG of that sprite is read once, turned into grey (luminance, alpha
 * kept) and kept as its own texture; drawn over the item with a dark shader colour it greys exactly the item's pixels,
 * never the background. Read again when the sprite object changes (resource reload). Other models get null: the caller
 * then only darkens. Pattern of Hudscope's XpRenderer (pixels of a PNG read with NativeImage).
 */
public final class GrayItems {
    /**
     * A grey icon.
     *
     * @param texture   its texture (size {@code size} x {@code size})
     * @param size      width and height in texture pixels (first frame of an animated texture)
     * @param top       first row with an opaque pixel
     * @param bottom    last row with an opaque pixel + 1 (top == bottom: no opaque pixel)
     */
    public record Gray(ResourceLocation texture, int size, int top, int bottom) {}

    private record Entry(TextureAtlasSprite sprite, @Nullable Gray gray) {}

    private static final Map<ResourceLocation, Entry> CACHE = new HashMap<>();
    private static final RandomSource RANDOM = RandomSource.create();
    private static int next;

    private GrayItems() {}

    /** The grey icon of this stack's model, or null if the model is not a single untinted sprite. */
    @Nullable
    public static Gray of(ItemStack stack) {
        Minecraft mc = Minecraft.getInstance();
        BakedModel model = mc.getItemRenderer().getModel(stack, mc.level, mc.player, 0);
        RANDOM.setSeed(42L);
        List<BakedQuad> quads = model.getQuads(null, null, RANDOM);
        TextureAtlasSprite sprite = null;
        for (BakedQuad quad : quads) {
            // item/generated gives layer 0 the tint index 0; it only matters with a colour handler, and Flaskborne registers
            // none for its flask (the item colours are not reachable from vanilla code, so other items count as tinted)
            boolean tinted = quad.isTinted() && !Flasks.isFlask(stack);
            if (tinted || sprite != null && quad.getSprite() != sprite) {
                return null;
            }
            sprite = quad.getSprite();
        }
        if (sprite == null) {
            return null;
        }
        ResourceLocation name = sprite.contents().name();
        Entry entry = CACHE.get(name);
        if (entry == null || entry.sprite != sprite) {
            if (entry != null && entry.gray != null) {
                mc.getTextureManager().release(entry.gray.texture());
            }
            entry = new Entry(sprite, make(mc, name));
            CACHE.put(name, entry);
        }
        return entry.gray;
    }

    @Nullable
    private static Gray make(Minecraft mc, ResourceLocation name) {
        ResourceLocation file = ResourceLocation.fromNamespaceAndPath(name.getNamespace(), "textures/" + name.getPath() + ".png");
        Optional<Resource> resource = mc.getResourceManager().getResource(file);
        if (resource.isEmpty()) {
            return null;
        }
        try (InputStream in = resource.get().open(); NativeImage source = NativeImage.read(in)) {
            int size = Math.min(source.getWidth(), source.getHeight());
            NativeImage gray = new NativeImage(size, size, false);
            int top = size;
            int bottom = 0;
            for (int y = 0; y < size; y++) {
                for (int x = 0; x < size; x++) {
                    int abgr = source.getPixelRGBA(x, y);
                    int a = abgr >>> 24;
                    int r = abgr & 0xFF;
                    int g = abgr >> 8 & 0xFF;
                    int b = abgr >> 16 & 0xFF;
                    int l = Math.min(255, Math.round(0.299f * r + 0.587f * g + 0.114f * b));
                    gray.setPixelRGBA(x, y, a << 24 | l << 16 | l << 8 | l);
                    if (a > 0) {
                        top = Math.min(top, y);
                        bottom = Math.max(bottom, y + 1);
                    }
                }
            }
            ResourceLocation id = Constants.id("hud_gray/" + next++);
            mc.getTextureManager().register(id, new DynamicTexture(gray));
            return new Gray(id, size, Math.min(top, bottom), bottom);
        } catch (IOException | RuntimeException e) {
            Constants.LOG.warn("Flaskborne HUD: cannot read {} for the grey icon, the flask is only darkened", file, e);
            return null;
        }
    }
}

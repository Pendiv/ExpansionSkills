package com.div.expansionskills.client.render;

import com.div.expansionskills.blockentity.SkillAltarBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.joml.Quaternionf;

public class SkillAltarRenderer implements BlockEntityRenderer<SkillAltarBlockEntity> {

    private final ItemRenderer itemRenderer;

    // 通常祭壇のアイテム表示高さ（ここを好みに合わせて調整）
    private static final float BASE_Y = 0.8f + 0.12f;

    // coreだけ追加で上げる量：3/16 = 0.1875
    private static final float CORE_EXTRA_Y = 3.0f / 16.0f;

    public SkillAltarRenderer(BlockEntityRendererProvider.Context context) {
        this.itemRenderer = Minecraft.getInstance().getItemRenderer();
    }

    @Override
    public void render(
            SkillAltarBlockEntity altar,
            float partialTick,
            PoseStack poseStack,
            MultiBufferSource bufferSource,
            int packedLight,
            int packedOverlay
    ) {
        ItemStack stack = altar.getDisplayStack();
        if (stack.isEmpty()) return;

        float x = 0.5f;
        float y = BASE_Y + (altar.isCoreAltar() ? CORE_EXTRA_Y : 0.0f);
        float z = 0.5f;

        // 角度：儀式中は 18秒で1回転（BE側で計算済み）、非儀式時は設置時の向き固定
        float yawDeg = altar.getRenderYawDeg(partialTick);

        poseStack.pushPose();
        // 位置決め → 回転 → スケール の順（回転中心ズレ防止）
        poseStack.translate(x, y, z);

        // 回転（Y軸）
        poseStack.mulPose(new Quaternionf().rotateY(yawDeg * Mth.DEG_TO_RAD));

        // サイズ：ブロック上に収まる程度
        float scale = 0.55f;
        poseStack.scale(scale, scale, scale);

        // Itemの描画
        itemRenderer.renderStatic(
                stack,
                ItemDisplayContext.FIXED,
                packedLight,
                OverlayTexture.NO_OVERLAY,
                poseStack,
                bufferSource,
                altar.getLevel(),
                0
        );

        poseStack.popPose();
    }
}

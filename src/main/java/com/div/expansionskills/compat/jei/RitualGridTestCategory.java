package com.div.expansionskills.compat.jei;

import com.mojang.blaze3d.systems.RenderSystem;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.helpers.IGuiHelper;

import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public class RitualGridTestCategory implements IRecipeCategory<RitualGridTestRecipe> {

    public static final ResourceLocation UID = new ResourceLocation("yourmodid", "ritual_grid_test");
    public static final RecipeType<RitualGridTestRecipe> RECIPE_TYPE =
            new RecipeType<>(UID, RitualGridTestRecipe.class);

    private static final int GRID = 15;
    private static final int CELL = 12;          // まずは12pxで試す（後で縮小/拡大）
    private static final int ORIGIN_X = 10;      // 描画開始位置
    private static final int ORIGIN_Y = 8;

    // 下部の出力スロット位置（格子の下に配置）
    private static final int OUT_X = ORIGIN_X + (GRID * CELL) - 18; // 右寄せ
    private static final int OUT_Y = ORIGIN_Y + (GRID * CELL) + 14;

    private final IDrawable background;
    private final IDrawable icon;
    private final Component title = Component.literal("Item Ritual Recipe - Grid Test (15x15)");

    public RitualGridTestCategory(IGuiHelper guiHelper) {
        // 背景は透明の空きキャンバスを用意
        int width = ORIGIN_X * 2 + GRID * CELL;
        int height = OUT_Y + 22; // 出力スロットが入る程度
        this.background = guiHelper.createBlankDrawable(width, height);
        this.icon = guiHelper.createDrawableItemStack(new ItemStack(Items.CRAFTING_TABLE));
    }

    @Override
    public RecipeType<RitualGridTestRecipe> getRecipeType() {
        return RECIPE_TYPE;
    }

    @Override
    public Component getTitle() {
        return title;
    }

    @Override
    public IDrawable getBackground() {
        return background;
    }

    @Override
    public IDrawable getIcon() {
        return icon;
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, RitualGridTestRecipe recipe, IFocusGroup focuses) {
        // テストなので出力だけ置く（入力はまだ無し）
        builder.addSlot(RecipeIngredientRole.OUTPUT, OUT_X, OUT_Y)
                .addItemStack(recipe.output());
    }

    @Override
    public void draw(RitualGridTestRecipe recipe, IRecipeSlotsView recipeSlotsView, GuiGraphics gg, double mouseX, double mouseY) {
        // 格子線の色（薄いグレー）
        int line = 0xFFB0B0B0;
        // 格子点（少し濃い）
        int dot = 0xFF8A8A8A;

        int left = ORIGIN_X;
        int top = ORIGIN_Y;
        int sizePx = GRID * CELL;

        // 外枠（少し太くしたければ2回引くなどで調整）
        gg.hLine(left, left + sizePx, top, line);
        gg.hLine(left, left + sizePx, top + sizePx, line);
        gg.vLine(left, top, top + sizePx, line);
        gg.vLine(left + sizePx, top, top + sizePx, line);

        // 内側の格子線
        for (int i = 1; i < GRID; i++) {
            int x = left + i * CELL;
            int y = top + i * CELL;
            gg.vLine(x, top, top + sizePx, line);
            gg.hLine(left, left + sizePx, y, line);
        }

        // 格子点（交点に1px）
        for (int gy = 0; gy <= GRID; gy++) {
            for (int gx = 0; gx <= GRID; gx++) {
                int px = left + gx * CELL;
                int py = top + gy * CELL;
                gg.fill(px, py, px + 1, py + 1, dot);
            }
        }

        // “ここに将来：配置アイテムの描画 or スロット配置”を載せる
    }

    // 1.20.1 JEIだとIFocusGroupが別パッケージの場合があるのでimportせずに型名で出すと楽なケースもある
    // ただIDEが解決してくれるはず。ここだけコンパイルでコケたら教えて。
}

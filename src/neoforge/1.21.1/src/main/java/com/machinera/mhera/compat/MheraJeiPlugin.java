package com.machinera.mhera.compat;

import com.machinera.mhera.compat.MheraRecipeCatalog.CategorySpec;
import com.machinera.mhera.compat.MheraRecipeCatalog.MachineRecipe;
import com.machinera.mhera.content.CompatMaterialVisibility;
import com.machinera.mhera.gui.DeviceScreen;
import com.machinera.mhera.industrial.WorkshopPlatform;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.RecipeTypes;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.drawable.IDrawableStatic;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.registration.IGuiHandlerRegistration;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/**
 * NeoForge 1.21.1 JEI plugin exposing Machinera machine recipe categories and furnace catalysts.
 */
@JeiPlugin
public final class MheraJeiPlugin implements IModPlugin {
    private final java.util.Set<String> hidden = new java.util.HashSet<>();
    private final Runnable updateItems = () -> Minecraft.getInstance().execute(this::refreshItems);
    private IJeiRuntime runtime;

    @Override
    public void registerGuiHandlers(IGuiHandlerRegistration registration) {
        registration.addGenericGuiContainerHandler(DeviceScreen.class, new DeviceJeiAreas());
    }

    @Override
    public void onRuntimeAvailable(IJeiRuntime runtime) {
        this.runtime = runtime;
        CompatMaterialVisibility.listen(updateItems);
        refreshItems();
    }

    @Override
    public void onRuntimeUnavailable() {
        CompatMaterialVisibility.unlisten(updateItems);
        runtime = null;
        hidden.clear();
    }

    private void refreshItems() {
        if (runtime == null) return;
        var ingredients = runtime.getIngredientManager();
        var catalog = CompatMaterialVisibility.current();
        for (String id : CompatMaterialVisibility.itemIds()) {
            ItemStack stack = WorkshopPlatform.itemStack(id, 1);
            if (stack.isEmpty()) continue;
            if (!catalog.visible(id)) {
                if (hidden.add(id))
                    ingredients.removeIngredientsAtRuntime(VanillaTypes.ITEM_STACK, List.of(stack));
            } else if (hidden.remove(id)) {
                ingredients.addIngredientsAtRuntime(VanillaTypes.ITEM_STACK, List.of(stack));
            }
        }
    }

    private static final ResourceLocation UID =
            ResourceLocation.fromNamespaceAndPath("mhera", "jei_plugin");
    private static final Map<String, RecipeType<MachineRecipe>> TYPES = createTypes();

    private static Map<String, RecipeType<MachineRecipe>> createTypes() {
        var map = new LinkedHashMap<String, RecipeType<MachineRecipe>>();
        for (var spec : MheraRecipeCatalog.CATEGORIES) {
            map.put(spec.id(), RecipeType.create("mhera", spec.id(), MachineRecipe.class));
        }
        return Map.copyOf(map);
    }

    @Override
    public ResourceLocation getPluginUid() {
        return UID;
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        IGuiHelper gui = registration.getJeiHelpers().getGuiHelper();
        for (var spec : MheraRecipeCatalog.CATEGORIES) {
            registration.addRecipeCategories(new MachineCategory(gui, spec, TYPES.get(spec.id())));
        }
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        var all = MheraRecipeCatalog.buildAll();
        for (var spec : MheraRecipeCatalog.CATEGORIES) {
            registration.addRecipes(TYPES.get(spec.id()), all.getOrDefault(spec, List.of()));
        }
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        for (var spec : MheraRecipeCatalog.CATEGORIES) {
            var type = TYPES.get(spec.id());
            for (ItemStack catalyst : MheraRecipeCatalog.catalysts(spec)) {
                registration.addRecipeCatalyst(catalyst, type);
            }
        }
        for (ItemStack stack : MheraRecipeCatalog.smeltingCatalysts()) {
            registration.addRecipeCatalyst(stack, RecipeTypes.SMELTING);
        }
    }

    private static final class MachineCategory implements IRecipeCategory<MachineRecipe> {
        private static final int WIDTH = 166;
        private static final int HEIGHT = 44;
        private static final int CHEMICAL_HEIGHT = 72;
        private final CategorySpec spec;
        private final RecipeType<MachineRecipe> type;
        private final IDrawable icon;
        private final IDrawableStatic slotBg;

        private boolean isChemicalPool() {
            return spec.id().equals("chemical_reaction_pool")
                    || spec.id().equals("heated_chemical_reaction_pool");
        }

        MachineCategory(IGuiHelper gui, CategorySpec spec, RecipeType<MachineRecipe> type) {
            this.spec = spec;
            this.type = type;
            this.icon = gui.createDrawableItemStack(MheraRecipeCatalog.icon(spec));
            this.slotBg = gui.getSlotDrawable();
        }

        @Override
        public RecipeType<MachineRecipe> getRecipeType() {
            return type;
        }

        @Override
        public Component getTitle() {
            return Component.translatable(spec.titleKey());
        }

        @Override
        public int getWidth() {
            return WIDTH;
        }

        @Override
        public int getHeight() {
            return isChemicalPool() ? CHEMICAL_HEIGHT : HEIGHT;
        }

        @Override
        public IDrawable getIcon() {
            return icon;
        }

        @Override
        public void setRecipe(
                IRecipeLayoutBuilder builder, MachineRecipe recipe, IFocusGroup focuses) {
            if (isChemicalPool()) {
                setChemicalRecipe(builder, recipe);
                return;
            }
            int inX = 6;
            for (var fluidIn : recipe.fluidInputs()) {
                var fluid = WorkshopPlatform.fluid(fluidIn.fluidId(), fluidIn.amountMb());
                if (!fluid.isEmpty()) {
                    builder.addSlot(RecipeIngredientRole.INPUT, inX, 12)
                            .setBackground(slotBg, -1, -1)
                            .setFluidRenderer(Math.max(1000L, fluidIn.amountMb()), false, 16, 16)
                            .addFluidStack(fluid.getFluid(), fluidIn.amountMb());
                    inX += 20;
                }
            }
            for (var input : recipe.itemInputs()) {
                var slot =
                        builder.addSlot(RecipeIngredientRole.INPUT, inX, 12)
                                .setBackground(slotBg, -1, -1)
                                .addItemStacks(input.stacks());
                if (input.isTag()) {
                    String label = "#" + input.tag();
                    slot.addRichTooltipCallback(
                            (view, tooltip) ->
                                    tooltip.add(
                                            Component.literal(label)
                                                    .withStyle(ChatFormatting.GRAY)));
                }
                inX += 20;
            }
            int arrowX = Math.max(46, inX + 6);
            int outX = Math.max(76, arrowX + 22);
            for (var output : recipe.itemOutputs()) {
                builder.addSlot(RecipeIngredientRole.OUTPUT, outX, 12)
                        .setBackground(slotBg, -1, -1)
                        .addItemStack(output);
                outX += 20;
            }
            for (var fluidOut : recipe.fluidOutputs()) {
                var fluid = WorkshopPlatform.fluid(fluidOut.fluidId(), fluidOut.amountMb());
                if (!fluid.isEmpty()) {
                    builder.addSlot(RecipeIngredientRole.OUTPUT, outX, 12)
                            .setBackground(slotBg, -1, -1)
                            .setFluidRenderer(Math.max(1000L, fluidOut.amountMb()), false, 16, 16)
                            .addFluidStack(fluid.getFluid(), fluidOut.amountMb());
                    outX += 20;
                }
            }
        }

        private void setChemicalRecipe(IRecipeLayoutBuilder builder, MachineRecipe recipe) {
            int col = 0;
            for (var fluidIn : recipe.fluidInputs()) {
                var fluid = WorkshopPlatform.fluid(fluidIn.fluidId(), fluidIn.amountMb());
                if (!fluid.isEmpty()) {
                    builder.addSlot(RecipeIngredientRole.INPUT, 4 + col * 19, 4)
                            .setBackground(slotBg, -1, -1)
                            .setFluidRenderer(Math.max(1000L, fluidIn.amountMb()), false, 16, 16)
                            .addFluidStack(fluid.getFluid(), fluidIn.amountMb());
                    col++;
                }
            }
            int idx = 0;
            for (var input : recipe.itemInputs()) {
                int x = 4 + (idx % 3) * 19;
                int y = 24 + (idx / 3) * 19;
                var slot =
                        builder.addSlot(RecipeIngredientRole.INPUT, x, y)
                                .setBackground(slotBg, -1, -1)
                                .addItemStacks(input.stacks());
                if (input.isTag()) {
                    String label = "#" + input.tag();
                    slot.addRichTooltipCallback(
                            (view, tooltip) ->
                                    tooltip.add(
                                            Component.literal(label)
                                                    .withStyle(ChatFormatting.GRAY)));
                }
                idx++;
            }
            int outCol = 0;
            for (var fluidOut : recipe.fluidOutputs()) {
                var fluid = WorkshopPlatform.fluid(fluidOut.fluidId(), fluidOut.amountMb());
                if (!fluid.isEmpty()) {
                    builder.addSlot(RecipeIngredientRole.OUTPUT, 104 + outCol * 19, 4)
                            .setBackground(slotBg, -1, -1)
                            .setFluidRenderer(Math.max(1000L, fluidOut.amountMb()), false, 16, 16)
                            .addFluidStack(fluid.getFluid(), fluidOut.amountMb());
                    outCol++;
                }
            }
            int outIdx = 0;
            for (var output : recipe.itemOutputs()) {
                int x = 104 + (outIdx % 3) * 19;
                int y = 24 + (outIdx / 3) * 19;
                builder.addSlot(RecipeIngredientRole.OUTPUT, x, y)
                        .setBackground(slotBg, -1, -1)
                        .addItemStack(output);
                outIdx++;
            }
        }

        @Override
        public void draw(
                MachineRecipe recipe,
                IRecipeSlotsView slotsView,
                GuiGraphics graphics,
                double mouseX,
                double mouseY) {
            var font = Minecraft.getInstance().font;
            if (isChemicalPool()) {
                graphics.drawString(font, "->", 76, 26, 0xFF404040, false);
                if (!recipe.note().isEmpty()) {
                    graphics.drawString(font, recipe.note(), 4, 62, 0xFF606060, false);
                }
                return;
            }
            int arrowX = Math.max(46, 6 + recipe.inputSlots() * 20 + 6);
            graphics.drawString(font, "->", arrowX, 16, 0xFF404040, false);
            if (!recipe.note().isEmpty()) {
                graphics.drawString(
                        font, recipe.note(), Math.max(4, arrowX - 8), 32, 0xFF606060, false);
            }
        }
    }
}

package com.machinera.mhera.compat;

import com.machinera.mhera.compat.MheraRecipeCatalog.CategorySpec;
import com.machinera.mhera.compat.MheraRecipeCatalog.MachineRecipe;
import com.machinera.mhera.industrial.WorkshopPlatform;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.RecipeTypes;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.recipe.types.IRecipeType;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

/**
 * NeoForge 26.x JEI plugin exposing all 18 Machinera machine recipe categories and furnace
 * catalysts.
 */
@JeiPlugin
public final class MheraJeiPlugin implements IModPlugin {
    private static final Identifier UID = Identifier.fromNamespaceAndPath("mhera", "jei_plugin");
    private static final Map<String, IRecipeType<MachineRecipe>> TYPES = createTypes();

    private static Map<String, IRecipeType<MachineRecipe>> createTypes() {
        var map = new LinkedHashMap<String, IRecipeType<MachineRecipe>>();
        for (var spec : MheraRecipeCatalog.CATEGORIES) {
            map.put(spec.id(), IRecipeType.create("mhera", spec.id(), MachineRecipe.class));
        }
        return Map.copyOf(map);
    }

    @Override
    public Identifier getPluginUid() {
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
                registration.addCraftingStation(type, catalyst);
            }
        }
        for (String furnace :
                new String[] {
                    "mhera:iron_furnace", "mhera:electric_furnace", "mhera:induction_furnace"
                }) {
            var stack = WorkshopPlatform.itemStack(furnace, 1);
            if (!stack.isEmpty()) {
                registration.addCraftingStation(RecipeTypes.SMELTING, stack);
            }
        }
    }

    private static final class MachineCategory implements IRecipeCategory<MachineRecipe> {
        private static final int WIDTH = 166;
        private static final int HEIGHT = 44;
        private final CategorySpec spec;
        private final IRecipeType<MachineRecipe> type;
        private final IDrawable icon;

        MachineCategory(IGuiHelper gui, CategorySpec spec, IRecipeType<MachineRecipe> type) {
            this.spec = spec;
            this.type = type;
            this.icon = gui.createDrawableItemStack(MheraRecipeCatalog.icon(spec));
        }

        @Override
        public IRecipeType<MachineRecipe> getRecipeType() {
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
            return HEIGHT;
        }

        @Override
        public IDrawable getIcon() {
            return icon;
        }

        @Override
        public void setRecipe(
                IRecipeLayoutBuilder builder, MachineRecipe recipe, IFocusGroup focuses) {
            int inX = 6;
            for (var fluidIn : recipe.fluidInputs()) {
                var fluid = WorkshopPlatform.fluid(fluidIn.fluidId(), fluidIn.amountMb());
                if (!fluid.isEmpty()) {
                    builder.addSlot(RecipeIngredientRole.INPUT, inX, 12)
                            .setStandardSlotBackground()
                            .setFluidRenderer(Math.max(1000L, fluidIn.amountMb()), false, 16, 16)
                            .addFluidStack(fluid.getFluid(), fluidIn.amountMb());
                    inX += 20;
                }
            }
            for (var input : recipe.itemInputs()) {
                var slot =
                        builder.addSlot(RecipeIngredientRole.INPUT, inX, 12)
                                .setStandardSlotBackground()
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
                        .setStandardSlotBackground()
                        .add(output);
                outX += 20;
            }
            for (var fluidOut : recipe.fluidOutputs()) {
                var fluid = WorkshopPlatform.fluid(fluidOut.fluidId(), fluidOut.amountMb());
                if (!fluid.isEmpty()) {
                    builder.addSlot(RecipeIngredientRole.OUTPUT, outX, 12)
                            .setStandardSlotBackground()
                            .setFluidRenderer(Math.max(1000L, fluidOut.amountMb()), false, 16, 16)
                            .addFluidStack(fluid.getFluid(), fluidOut.amountMb());
                    outX += 20;
                }
            }
        }

        @Override
        public void draw(
                MachineRecipe recipe,
                IRecipeSlotsView slotsView,
                GuiGraphicsExtractor graphics,
                double mouseX,
                double mouseY) {
            int arrowX = Math.max(46, 6 + recipe.inputSlots() * 20 + 6);
            var font = Minecraft.getInstance().font;
            graphics.text(font, "->", arrowX, 16, 0xFF404040, false);
            if (!recipe.note().isEmpty()) {
                graphics.text(font, recipe.note(), Math.max(4, arrowX - 8), 32, 0xFF606060, false);
            }
        }
    }
}

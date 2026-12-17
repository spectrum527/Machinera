package com.machinera.mhera.compat;

import com.machinera.mhera.compat.MheraRecipeCatalog.CategorySpec;
import com.machinera.mhera.compat.MheraRecipeCatalog.FluidAmount;
import com.machinera.mhera.compat.MheraRecipeCatalog.ItemInput;
import com.machinera.mhera.compat.MheraRecipeCatalog.MachineRecipe;
import com.machinera.mhera.industrial.WorkshopPlatform;
import dev.emi.emi.api.EmiEntrypoint;
import dev.emi.emi.api.EmiPlugin;
import dev.emi.emi.api.EmiRegistry;
import dev.emi.emi.api.recipe.BasicEmiRecipe;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.recipe.VanillaEmiRecipeCategories;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.widget.WidgetHolder;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.ItemStack;

/** NeoForge 1.21.1 EMI plugin exposing Machinera machine recipe categories and furnace stations. */
@EmiEntrypoint
public final class MheraEmiPlugin implements EmiPlugin {
    @Override
    public void register(EmiRegistry registry) {
        registry.addGenericExclusionArea(new DeviceEmiAreas());
        // EMI reconstructs this registry on reload. Evaluate the live tag snapshot in the filter.
        registry.removeEmiStacks(
                stack ->
                        stack.getId() != null
                                && !com.machinera.mhera.content.CompatMaterialVisibility.current()
                                        .visible(stack.getId().toString()));
        var all = MheraRecipeCatalog.buildAll();
        for (var spec : MheraRecipeCatalog.CATEGORIES) {
            var category = createCategory(spec);
            registry.addCategory(category);
            for (ItemStack catalyst : MheraRecipeCatalog.catalysts(spec)) {
                registry.addWorkstation(category, EmiStack.of(catalyst));
            }
            for (MachineRecipe recipe : all.getOrDefault(spec, List.of())) {
                registry.addRecipe(new MheraMachineEmiRecipe(category, recipe));
            }
        }
        for (ItemStack stack : MheraRecipeCatalog.smeltingCatalysts()) {
            registry.addWorkstation(VanillaEmiRecipeCategories.SMELTING, EmiStack.of(stack));
        }
    }

    private static EmiRecipeCategory createCategory(CategorySpec spec) {
        var id = ResourceLocation.fromNamespaceAndPath("mhera", spec.id());
        var icon = EmiStack.of(MheraRecipeCatalog.icon(spec));
        if (!spec.blockTitle()) {
            return new EmiRecipeCategory(id, icon);
        }
        return new EmiRecipeCategory(id, icon) {
            @Override
            public Component getName() {
                return Component.translatable(spec.titleKey());
            }
        };
    }

    private record InputSlot(EmiIngredient ingredient, String fallbackTag) {}

    private record FluidSlot(EmiStack stack, int capacity) {}

    private static InputSlot toInputSlot(ItemInput input) {
        if (!input.isTag()) {
            return new InputSlot(EmiStack.of(input.stacks().get(0)), null);
        }
        var loc = ResourceLocation.tryParse(input.tag());
        if (loc != null) {
            var tagIngredient =
                    EmiIngredient.of(TagKey.create(Registries.ITEM, loc), input.count());
            if (!tagIngredient.isEmpty()
                    && tagIngredient.getEmiStacks().size() >= input.stacks().size()) {
                return new InputSlot(tagIngredient, null);
            }
        }
        var choices = input.stacks().stream().map(EmiStack::of).toList();
        return new InputSlot(EmiIngredient.of(choices, input.count()), input.tag());
    }

    private static FluidSlot toFluidSlot(FluidAmount amount) {
        var fluid = WorkshopPlatform.fluid(amount.fluidId(), amount.amountMb());
        if (fluid.isEmpty()) return null;
        return new FluidSlot(
                EmiStack.of(fluid.getFluid(), amount.amountMb()),
                Math.max(1000, amount.amountMb()));
    }

    private static boolean isChemicalGrid(String recipeId) {
        return recipeId.startsWith("chemical_reaction_pool_")
                || recipeId.startsWith("heated_chemical_reaction_pool_");
    }

    private static final class MheraMachineEmiRecipe extends BasicEmiRecipe {
        private final List<InputSlot> itemSlots = new ArrayList<>();
        private final List<FluidSlot> fluidInputSlots = new ArrayList<>();
        private final List<EmiStack> itemOutputSlots = new ArrayList<>();
        private final List<FluidSlot> fluidOutputSlots = new ArrayList<>();
        private final boolean chemicalGrid;
        private final String note;

        MheraMachineEmiRecipe(EmiRecipeCategory category, MachineRecipe recipe) {
            super(
                    category,
                    ResourceLocation.fromNamespaceAndPath(
                            "mhera", "/" + recipe.id().replaceAll("[^a-z0-9/._-]", "_")),
                    isChemicalGrid(recipe.id())
                            ? 166
                            : Math.max(
                                    154, 44 + recipe.inputSlots() * 20 + recipe.outputSlots() * 20),
                    isChemicalGrid(recipe.id()) ? 72 : recipe.note().isEmpty() ? 34 : 42);
            this.chemicalGrid = isChemicalGrid(recipe.id());
            this.note = recipe.note();
            for (var fluidIn : recipe.fluidInputs()) {
                var slot = toFluidSlot(fluidIn);
                if (slot != null) {
                    fluidInputSlots.add(slot);
                    this.inputs.add(slot.stack());
                }
            }
            for (var in : recipe.itemInputs()) {
                var slot = toInputSlot(in);
                itemSlots.add(slot);
                this.inputs.add(slot.ingredient());
            }
            for (var out : recipe.itemOutputs()) {
                var stack = EmiStack.of(out);
                itemOutputSlots.add(stack);
                this.outputs.add(stack);
            }
            for (var fluidOut : recipe.fluidOutputs()) {
                var slot = toFluidSlot(fluidOut);
                if (slot != null) {
                    fluidOutputSlots.add(slot);
                    this.outputs.add(slot.stack());
                }
            }
        }

        @Override
        public void addWidgets(WidgetHolder widgets) {
            if (chemicalGrid) {
                int col = 0;
                for (var fluidIn : fluidInputSlots) {
                    widgets.addTank(fluidIn.stack(), 4 + col * 19, 4, 18, 18, fluidIn.capacity());
                    col++;
                }
                int idx = 0;
                for (var in : itemSlots) {
                    var widget =
                            widgets.addSlot(
                                    in.ingredient(), 4 + (idx % 3) * 19, 24 + (idx / 3) * 19);
                    if (in.fallbackTag() != null) {
                        widget.appendTooltip(
                                Component.literal("#" + in.fallbackTag())
                                        .withStyle(ChatFormatting.GRAY));
                    }
                    idx++;
                }
                widgets.addFillingArrow(68, 22, 3000);
                if (!note.isEmpty()) {
                    widgets.addText(Component.literal(note), 4, 62, 0xFF606060, false);
                }
                int outCol = 0;
                for (var fluidOut : fluidOutputSlots) {
                    widgets.addTank(
                                    fluidOut.stack(),
                                    104 + outCol * 19,
                                    4,
                                    18,
                                    18,
                                    fluidOut.capacity())
                            .recipeContext(this);
                    outCol++;
                }
                int outIdx = 0;
                for (var out : itemOutputSlots) {
                    widgets.addSlot(out, 104 + (outIdx % 3) * 19, 24 + (outIdx / 3) * 19)
                            .recipeContext(this);
                    outIdx++;
                }
                return;
            }
            int x = 6;
            for (var fluidIn : fluidInputSlots) {
                widgets.addTank(fluidIn.stack(), x, 8, 18, 18, fluidIn.capacity());
                x += 20;
            }
            for (var in : itemSlots) {
                var widget = widgets.addSlot(in.ingredient(), x, 8);
                if (in.fallbackTag() != null) {
                    widget.appendTooltip(
                            Component.literal("#" + in.fallbackTag())
                                    .withStyle(ChatFormatting.GRAY));
                }
                x += 20;
            }
            widgets.addFillingArrow(x + 4, 8, 3000);
            if (!note.isEmpty()) {
                widgets.addText(Component.literal(note), Math.max(4, x), 30, 0xFF606060, false);
            }
            int outX = x + 34;
            for (var out : itemOutputSlots) {
                widgets.addSlot(out, outX, 8).recipeContext(this);
                outX += 20;
            }
            for (var fluidOut : fluidOutputSlots) {
                widgets.addTank(fluidOut.stack(), outX, 8, 18, 18, fluidOut.capacity())
                        .recipeContext(this);
                outX += 20;
            }
        }
    }
}

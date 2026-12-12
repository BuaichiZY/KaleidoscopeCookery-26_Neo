package cookery.regression;

import com.github.ysbbbbbb.kaleidoscopecookery.crafting.recipe.TeapotRecipe;
import com.github.ysbbbbbb.kaleidoscopecookery.init.ModSoupBases;
import mezz.jei.api.gui.IRecipeLayoutDrawable;
import mezz.jei.api.recipe.RecipeIngredientRole;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeHolder;

@mezz.jei.api.JeiPlugin
public final class JeiRegression implements mezz.jei.api.IModPlugin {
    private static mezz.jei.api.runtime.IJeiRuntime runtime;
    public net.minecraft.resources.Identifier getPluginUid() {
        return net.minecraft.resources.Identifier.parse("cookery_regression:jei");
    }
    public void onRuntimeAvailable(mezz.jei.api.runtime.IJeiRuntime value) { runtime = value; }
    @SuppressWarnings({"rawtypes", "unchecked"})
    static void verify() {
        ClientRegression.check(runtime != null, "JEI runtime missing");
        var manager = runtime.getRecipeManager();
        var categories = manager.createRecipeCategoryLookup().includeHidden().get()
            .filter(c -> c.getRecipeType().getUid().getNamespace().equals("kaleidoscope_cookery")).toList();
        ClientRegression.check(categories.size() == 9, "JEI category count=" + categories.size());
        int teapotLayouts = 0, milkLayouts = 0;
        for (var category : categories) {
            var recipes = manager.createRecipeLookup(category.getRecipeType()).includeHidden().get().toList();
            ClientRegression.check(!recipes.isEmpty(), "JEI empty category " + category.getRecipeType().getUid());
            for (var recipe : recipes) {
                var layout = manager.createRecipeLayoutDrawable((mezz.jei.api.recipe.category.IRecipeCategory) category, recipe,
                    runtime.getJeiHelpers().getFocusFactory().getEmptyFocusGroup());
                ClientRegression.check(layout.isPresent(), "JEI failed recipe layout " + category.getRecipeType().getUid());
                if (recipe instanceof net.minecraft.world.item.crafting.RecipeHolder<?> holder
                    && holder.value() instanceof com.github.ysbbbbbb.kaleidoscopecookery.crafting.recipe.ChoppingBoardRecipe chopping) {
                    var view = (mezz.jei.api.gui.IRecipeLayoutDrawable<?>) layout.get();
                    var slots = view.getRecipeSlotsView().getSlotViews(mezz.jei.api.recipe.RecipeIngredientRole.OUTPUT);
                    ClientRegression.check(slots.size() == chopping.getResults().size(), "JEI chopping output count " + holder.id());
                    for (int i = 0; i < slots.size(); i++) {
                        var shown = slots.get(i).getDisplayedItemStack().orElseThrow();
                        ClientRegression.check(net.minecraft.world.item.ItemStack.matches(shown, chopping.getResults().get(i)),
                            "JEI chopping output mismatch " + holder.id());
                    }
                }
                if (recipe instanceof RecipeHolder<?> holder && holder.value() instanceof TeapotRecipe tea) {
                    var view = (IRecipeLayoutDrawable<?>) layout.orElseThrow();
                    var expected = tea.result().copyWithCount(TeapotRecipe.OUTPUT_COUNT);
                    var outputSlots = view.getRecipeSlotsView().getSlotViews(RecipeIngredientRole.OUTPUT);
                    ClientRegression.check(outputSlots.size() == 1
                            && outputSlots.getFirst().getDisplayedItemStack().filter(shown -> ItemStack.matches(shown, expected)).isPresent(),
                        "JEI teapot output " + holder.id());
                    view.setPosition(0, 0);
                    ClientRegression.check(view.getItemStackUnderMouse(136, 58).filter(shown -> ItemStack.matches(shown, expected)).isPresent()
                            && view.getItemStackUnderMouse(136, 40).isEmpty(),
                        "JEI teapot output slot position " + holder.id());
                    teapotLayouts++;
                    if (ModSoupBases.MILK.equals(tea.teaFluid())) {
                        ClientRegression.check(view.getItemStackUnderMouse(73, 11).filter(shown -> shown.is(Items.MILK_BUCKET)).isPresent(),
                            "JEI teapot milk bucket " + holder.id());
                        milkLayouts++;
                    }
                }
            }
            ClientRegression.log("JEI " + category.getRecipeType().getUid() + " recipes/layouts=" + recipes.size());
        }
        ClientRegression.check(teapotLayouts > 0 && milkLayouts > 0, "Missing JEI tea or milk recipe");
        ClientRegression.log("JEI_TEAPOT outputs=" + teapotLayouts + " milk=" + milkLayouts + " slot position verified");
    }
}

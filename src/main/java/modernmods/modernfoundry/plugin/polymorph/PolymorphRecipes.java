package modernmods.modernfoundry.plugin.polymorph;

import com.illusivesoulworks.polymorph.api.PolymorphApi;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;

import javax.annotation.Nullable;

/** Calls into the Polymorph API. Only use after checking {@link PolymorphPlugin#isLoaded()}. */
public class PolymorphRecipes {
  /** Finds the recipe the player selected for this input, also sending them the list of conflicting recipes */
  @Nullable
  public static RecipeHolder<CraftingRecipe> findRecipe(ServerPlayer player, CraftingInput input) {
    return PolymorphApi.getInstance().getRecipeManager()
        .getPlayerRecipe(player.containerMenu, RecipeType.CRAFTING, input, player.level(), player)
        .orElse(null);
  }
}

package modernmods.modernfoundry.tables.block.entity.table;

import lombok.Getter;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import modernmods.modernfoundry.compat.neoforged.neoforge.common.ForgeHooks;
import modernmods.modernfoundry.compat.neoforged.neoforge.common.util.LazyOptional;
import modernmods.modernfoundry.compat.neoforged.neoforge.event.ForgeEventFactory;
import modernmods.modernfoundry.TConstruct;
import modernmods.modernfoundry.common.network.TinkerNetwork;
import modernmods.modernfoundry.plugin.polymorph.PolymorphPlugin;
import modernmods.modernfoundry.plugin.polymorph.PolymorphRecipes;
import modernmods.modernfoundry.shared.inventory.ConfigurableInvWrapperCapability;
import modernmods.modernfoundry.tables.TinkerTables;
import modernmods.modernfoundry.tables.block.entity.inventory.CraftingContainerWrapper;
import modernmods.modernfoundry.tables.block.entity.inventory.LazyResultContainer;
import modernmods.modernfoundry.tables.block.entity.inventory.LazyResultContainer.ILazyCrafter;
import modernmods.modernfoundry.tables.menu.CraftingStationContainerMenu;
import modernmods.modernfoundry.tables.network.UpdateCraftingRecipePacket;

import javax.annotation.Nullable;
import java.util.Collections;

public class CraftingStationBlockEntity extends RetexturedTableBlockEntity implements ILazyCrafter {
  public static final Component UNCRAFTABLE = TConstruct.makeTranslation("gui", "crafting_station.uncraftable");
  private static final Component NAME = TConstruct.makeTranslation("gui", "crafting_station");

  /** Last crafted crafting recipe */
  @Nullable
  private RecipeHolder<CraftingRecipe> lastRecipe;
  /** Last player who opened the station or picked a recipe, only used with Polymorph. All viewers share one result. */
  @Nullable
  private ServerPlayer recipeUser;
  /** Result inventory, lazy loads results */
  @Getter
  private final LazyResultContainer craftingResult;
  /** Crafting inventory for the recipe calls */
  private final CraftingContainerWrapper craftingInventory;

  public CraftingStationBlockEntity(BlockPos pos, BlockState state) {
    super(TinkerTables.craftingStationTile.get(), pos, state, NAME, 9);
    this.itemHandler = new ConfigurableInvWrapperCapability(this, false, false);
    // TODO(neoforge-capabilities): itemHandlerCap removed; re-expose item handler via RegisterCapabilitiesEvent
    this.craftingInventory = new CraftingContainerWrapper(this, 3, 3);
    this.craftingResult = new LazyResultContainer(this);
  }

  @Nullable
  @Override
  public AbstractContainerMenu createMenu(int menuId, Inventory playerInventory, Player playerEntity) {
    return new CraftingStationContainerMenu(menuId, playerInventory, this);
  }

  public AABB getRenderBoundingBox() {
    return new AABB(worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(), worldPosition.getX() + 1, worldPosition.getY() + 2, worldPosition.getZ() + 1);
  }

  /* Crafting */

  @Override
  public ItemStack calcResult(@Nullable Player player) {
    if (this.level == null) {
      return ItemStack.EMPTY;
    }
    ServerPlayer chooser = findRecipeChooser(player);
    if (isEmpty()) {
      // Polymorph needs to hear about the empty grid, otherwise it keeps showing the previous recipe list
      if (chooser != null) {
        PolymorphRecipes.findRecipe(chooser, CraftingInput.EMPTY);
      }
      return ItemStack.EMPTY;
    }
    // assume empty unless we learn otherwise
    ItemStack result = ItemStack.EMPTY;
    if (!this.level.isClientSide && this.level.getServer() != null) {
      RecipeManager manager = this.level.getServer().getRecipeManager();

      // first, try the cached recipe
      ForgeHooks.setCraftingPlayer(player);
      CraftingInput input = this.craftingInventory.asCraftingInput();
      RecipeHolder<CraftingRecipe> recipe = lastRecipe;
      // if it does not match, find a new recipe
      // note we intentionally have no player access during matches, that could lead to an unstable recipe
      if (chooser != null) {
        // always ask, as the cached recipe may no longer be the selected one even if it still matches
        recipe = PolymorphRecipes.findRecipe(chooser, input);
      }
      else if (recipe == null || !recipe.value().matches(input, this.level)) {
        recipe = manager.getRecipeFor(RecipeType.CRAFTING, input, this.level).orElse(null);
      }

      // if we have a recipe, fetch its result
      if (recipe != null) {
        result = recipe.value().assemble(input, level.registryAccess());

        // sync if the recipe is different
        if (recipe != lastRecipe) {
          this.lastRecipe = recipe;
          this.syncToRelevantPlayers(this::syncRecipe);
        }
      }
      ForgeHooks.setCraftingPlayer(null);
    }
    else if (this.lastRecipe != null && this.lastRecipe.value().matches(this.craftingInventory.asCraftingInput(), this.level)) {
      ForgeHooks.setCraftingPlayer(player);
      result = this.lastRecipe.value().assemble(this.craftingInventory.asCraftingInput(), level.registryAccess());
      ForgeHooks.setCraftingPlayer(null);
    }
    return result;
  }

  /**
   * Recalculates the result using the recipe the player selected in Polymorph, then syncs it
   * @param player  Player with this station open
   */
  public void refreshRecipe(ServerPlayer player) {
    this.recipeUser = player;
    // forgetting the recipe ensures the new one is sent to the clients
    this.lastRecipe = null;
    this.craftingResult.clearContent();
    this.craftingResult.getResult();
    player.containerMenu.broadcastChanges();
  }

  /**
   * Finds the player whose Polymorph selection applies. The result is usually calculated without a player, so we cannot rely on the parameter.
   * @param player  Player passed to the calculation, if any
   * @return  Player with this station open, or null if there is none or Polymorph is not installed
   */
  @Nullable
  private ServerPlayer findRecipeChooser(@Nullable Player player) {
    if (!PolymorphPlugin.isLoaded() || !(this.level instanceof ServerLevel serverLevel)) {
      return null;
    }
    if (player instanceof ServerPlayer serverPlayer && isUsing(serverPlayer)) {
      return serverPlayer;
    }
    if (recipeUser != null && !recipeUser.isRemoved() && isUsing(recipeUser)) {
      return recipeUser;
    }
    return serverLevel.players().stream().filter(this::isUsing).findFirst().orElse(null);
  }

  /** Checks if the player currently has this station open */
  private boolean isUsing(Player player) {
    return player.containerMenu instanceof CraftingStationContainerMenu menu && menu.getTile() == this;
  }

  /**
   * Gets the player sensitive crafting result, also validating the player has access to this recipe
   * @param player  Player
   * @return  Player sensitive result
   */
  public ItemStack getResultForPlayer(Player player) {
    ForgeHooks.setCraftingPlayer(player);
    RecipeHolder<CraftingRecipe> recipe = this.lastRecipe; // local variable just to prevent race conditions if the field changes, though that is unlikely

    // try matches again now that we have player access
    CraftingInput input = craftingInventory.asCraftingInput();
    if (recipe == null || this.level == null || !recipe.value().matches(input, level)) {
      ForgeHooks.setCraftingPlayer(null);
      return ItemStack.EMPTY;
    }

    // check if the player has access to the recipe, if not give up
    // Disabled because this is an absolute mess of logic, and the gain is rather small, treating this like a furnace instead
    // note the gamerule is client side only anyways, so you would have to sync it, such as in the container
    // if you want limited crafting, disable the crafting station, the design of the station is incompatible with the game rule and vanilla syncing
//    if (!recipe.isDynamic() && world.getGameRules().getBoolean(GameRules.DO_LIMITED_CRAFTING)) {
//      // mojang, why can't PlayerEntity just have a RecipeBook getter, why must I go through the sided classes? grr
//      boolean locked;
//      if (!world.isRemote) {
//        locked = player instanceof ServerPlayerEntity && !((ServerPlayerEntity) player).getRecipeBook().isUnlocked(recipe);
//      } else {
//        locked = DistExecutor.unsafeCallWhenOn(Dist.CLIENT, () -> () -> player instanceof ClientPlayerEntity && !((ClientPlayerEntity) player).getRecipeBook().isUnlocked(recipe));
//      }
//      // if the player cannot craft this, block crafting
//      if (locked) {
//        ForgeHooks.setCraftingPlayer(null);
//        return ItemStack.EMPTY;
//      }
//    }

    ItemStack result = recipe.value().assemble(input, level.registryAccess());
    ForgeHooks.setCraftingPlayer(null);
    return result;
  }

  /**
   * Removes the result from this inventory, updating inputs and triggering recipe hooks
   * @param player  Player taking result
   * @param result  Result removed
   * @param amount  Number of times crafted
   */
  public void takeResult(Player player, ItemStack result, int amount) {
    RecipeHolder<CraftingRecipe> recipe = this.lastRecipe; // local variable just to prevent race conditions if the field changes, though that is unlikely
    if (recipe == null || this.level == null) {
      return;
    }

    // fire crafting events
    if (!recipe.value().isSpecial()) {
      // unlock the recipe if it was not unlocked, so it shows in the recipe book
      player.awardRecipes(Collections.singleton(recipe));
    }
    result.onCraftedBy(this.level, player, amount);
    ForgeEventFactory.firePlayerCraftingEvent(player, result, this.craftingInventory);

    // update all slots in the inventory
    // remove remaining items
    ForgeHooks.setCraftingPlayer(player);
    CraftingInput.Positioned positionedInput = CraftingInput.ofPositioned(craftingInventory.getWidth(), craftingInventory.getHeight(), craftingInventory.getItems());
    CraftingInput input = positionedInput.input();
    NonNullList<ItemStack> remaining = recipe.value().getRemainingItems(input);
    ForgeHooks.setCraftingPlayer(null);
    for (int i = 0; i < input.size(); ++i) {
      int recipeColumn = i % input.width();
      int recipeRow = i / input.width();
      int slot = positionedInput.left() + recipeColumn + (positionedInput.top() + recipeRow) * craftingInventory.getWidth();
      ItemStack original = this.getItem(slot);
      ItemStack newStack = i < remaining.size() ? remaining.get(i) : ItemStack.EMPTY;

      // if empty or size 1, set directly (decreases by 1)
      if (original.isEmpty() || original.getCount() == 1) {
        this.setItem(slot, newStack);
      }
      else if (ItemStack.isSameItemSameComponents(original, newStack)) {
        // if matching, merge (decreasing by 1
        newStack.grow(original.getCount() - 1);
        this.setItem(slot, newStack);
      }
      else {
        // directly update the slot
        this.setItem(slot, original.copyWithCount(original.getCount() - 1));
        // otherwise, drop the item as the player
        if (!newStack.isEmpty() && !player.getInventory().add(newStack)) {
          player.drop(newStack, false);
        }
      }
    }
  }

  /** Sends a message alerting the player this item is currently uncraftable, typically due to gamerules */
  public void notifyUncraftable(Player player) {
    // if empty, send a message so the player is more aware of why they cannot craft it, sent to chat as status bar is not visible
    // TODO: consider moving into the UI somewhere
    if (level != null && !level.isClientSide) {
      player.displayClientMessage(CraftingStationBlockEntity.UNCRAFTABLE, false);
    }
  }

  @Override
  public void onCraft(Player player, ItemStack result, int amount) {
    // update the inputs and trigger recipe hooks
    if (amount != 0 && !result.isEmpty()) {
      takeResult(player, result, amount);
    }
  }

  @Override
  public void setItem(int slot, ItemStack itemstack) {
    super.setItem(slot, itemstack);
    // clear the crafting result when the matrix changes so we recalculate the result
    this.craftingResult.clearContent();
  }


  /* Syncing */

  /**
   * Sends the current recipe to the given player
   * @param player  Player to send an update to
   */
  public void syncRecipe(Player player) {
    // must have a last recipe and a server world
    if (this.lastRecipe != null && this.level != null && !this.level.isClientSide && player instanceof ServerPlayer) {
      TinkerNetwork.getInstance().sendTo(new UpdateCraftingRecipePacket(this.worldPosition, this.lastRecipe), (ServerPlayer) player);
    }
  }

  /**
   * Updates the recipe from the server
   * @param recipe  New recipe
   */
  public void updateRecipe(RecipeHolder<CraftingRecipe> recipe) {
    this.lastRecipe = recipe;
    this.craftingResult.clearContent();
  }
}

package modernmods.modernfoundry.plugin.polymorph;

import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerContainerEvent;
import modernmods.modernfoundry.TConstruct;
import modernmods.modernfoundry.tables.menu.CraftingStationContainerMenu;

/** Optional Polymorph support. This class must not reference Polymorph types, as it loads even when the mod is absent. */
@EventBusSubscriber(modid = TConstruct.MOD_ID)
public class PolymorphPlugin {
  private static final String MOD_ID = "polymorph";

  /** Checks if Polymorph is installed, required before calling any class that uses its API */
  public static boolean isLoaded() {
    return ModList.get().isLoaded(MOD_ID);
  }

  /**
   * The crafting station keeps its grid and result between uses, so it recalculates when opened to send Polymorph the recipe list.
   * This event fires after the station menu becomes the player's open menu, which Polymorph requires.
   */
  @SubscribeEvent
  static void onContainerOpen(PlayerContainerEvent.Open event) {
    if (isLoaded() && event.getEntity() instanceof ServerPlayer player
        && event.getContainer() instanceof CraftingStationContainerMenu menu && menu.getTile() != null) {
      menu.getTile().refreshRecipe(player);
    }
  }
}

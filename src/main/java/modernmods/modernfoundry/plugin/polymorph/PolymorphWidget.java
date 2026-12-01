package modernmods.modernfoundry.plugin.polymorph;

import com.illusivesoulworks.polymorph.api.client.PolymorphWidgets;
import com.illusivesoulworks.polymorph.api.client.widgets.PlayerRecipesWidget;
import net.minecraft.world.inventory.Slot;
import modernmods.modernfoundry.tables.menu.CraftingStationContainerMenu;
import modernmods.modernfoundry.tables.menu.slot.PlayerSensitiveLazyResultSlot;

/** Adds the Polymorph recipe button to the crafting station. Client only, and only use after checking {@link PolymorphPlugin#isLoaded()}. */
class PolymorphWidget {
  static void register() {
    // Polymorph cannot find our result slot on its own, as it is not a vanilla result container
    PolymorphWidgets.getInstance().registerWidget(screen -> {
      if (screen.getMenu() instanceof CraftingStationContainerMenu menu) {
        for (Slot slot : menu.slots) {
          if (slot instanceof PlayerSensitiveLazyResultSlot) {
            return new PlayerRecipesWidget(screen, slot);
          }
        }
      }
      return null;
    });
  }
}

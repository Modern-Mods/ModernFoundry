package modernmods.modernfoundry.plugin.polymorph;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.EventBusSubscriber.Bus;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import modernmods.modernfoundry.TConstruct;

/** Client setup for Polymorph support. This class must not reference Polymorph types, as it loads even when the mod is absent. */
@EventBusSubscriber(modid = TConstruct.MOD_ID, bus = Bus.MOD, value = Dist.CLIENT)
public class PolymorphClientPlugin {
  @SubscribeEvent
  static void clientSetup(FMLClientSetupEvent event) {
    if (PolymorphPlugin.isLoaded()) {
      event.enqueueWork(() -> PolymorphWidget.register());
    }
  }
}

package modernmods.modernfoundry.shared.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.items.IItemHandler;
import modernmods.hilt.block.InventoryBlock;

/**
 * Inventory block which properly drops its contents when removed.
 * <p>
 * Hilt's {@link InventoryBlock} looks up the item capability using only the position. By the time {@code onRemove} runs, the level already contains the new state,
 * so that lookup finds nothing and the contents are lost with the block entity. Passing the old state and the block entity makes the lookup succeed.
 */
public abstract class DroppingInventoryBlock extends InventoryBlock {
  protected DroppingInventoryBlock(Properties properties) {
    super(properties);
  }

  @SuppressWarnings("deprecation")
  @Override
  @Deprecated
  public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean isMoving) {
    if (!state.is(newState.getBlock())) {
      BlockEntity blockEntity = level.getBlockEntity(pos);
      if (blockEntity != null) {
        IItemHandler inventory = level.getCapability(Capabilities.ItemHandler.BLOCK, pos, state, blockEntity, null);
        if (inventory != null) {
          // dropping empties the stacks, so nothing can drop twice if Hilt starts finding the inventory itself
          dropInventoryItems(state, level, pos, inventory);
        }
      }
    }
    super.onRemove(state, level, pos, newState, isMoving);
  }
}

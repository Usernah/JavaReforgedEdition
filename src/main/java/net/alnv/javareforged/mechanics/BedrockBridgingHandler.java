package net.alnv.javareforged.mechanics;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/**
 * Maneja la mecánica de construcción estilo Bedrock.
 * No se utiliza @EventBusSubscriber, ya que se registra manualmente
 * en la clase principal del mod para mayor compatibilidad.
 */
public class BedrockBridgingHandler {

    /**
     * Se suscribe al evento RightClickItem, que es cancelable y más apropiado
     * para interceptar el uso de un ítem antes de que ocurra su acción por defecto.
     */
    @SubscribeEvent
    public static void onRightClickItem(PlayerInteractEvent.RightClickItem event) {
        Player player = event.getEntity();
        Level level = event.getLevel();
        
        // La lógica de colocación solo se ejecuta en el servidor.
        if (level.isClientSide()) {
            return;
        }

        ItemStack heldItem = event.getItemStack();
        Item item = heldItem.getItem();

        // Verificaciones: debe ser un BlockItem y el jugador no debe estar agachado.
        if (!(item instanceof BlockItem) || player.isCrouching() || player.isSpectator()) {
            return;
        }
        
        BlockPos posBeneath = player.blockPosition().below();
        BlockState stateBeneath = level.getBlockState(posBeneath);
        Direction lookDirection = player.getDirection();

        // Si el bloque debajo del jugador puede sostener una nueva construcción en la dirección que mira...
        if (stateBeneath.isFaceSturdy(level, posBeneath, lookDirection)) {
            BlockPos targetPos = posBeneath.relative(lookDirection);

            // Y si el espacio de destino está vacío y sin colisiones...
            if (level.isEmptyBlock(targetPos) && level.noCollision(new AABB(targetPos))) {
                BlockItem blockItem = (BlockItem) item;

                // Creamos un contexto de colocación simulando un clic en la cara del bloque inferior.
                BlockHitResult fakeHitResult = new BlockHitResult(
                    Vec3.atCenterOf(posBeneath), lookDirection, posBeneath, false
                );
                BlockPlaceContext context = new BlockPlaceContext(player, event.getHand(), heldItem, fakeHitResult);

                // CORRECCIÓN: Usamos blockItem.getBlock().getStateForPlacement() que es público.
                final Block block = blockItem.getBlock();
                BlockState blockToPlace = block.getStateForPlacement(context);

                if (blockToPlace == null) return;

                level.setBlock(targetPos, blockToPlace, 3);

                SoundType soundType = blockToPlace.getSoundType();
                level.playSound(null, targetPos, soundType.getPlaceSound(), SoundSource.BLOCKS, (soundType.getVolume() + 1.0F) / 2.0F, soundType.getPitch() * 0.8F);

                if (!player.getAbilities().instabuild) {
                    heldItem.shrink(1);
                }

                player.swing(event.getHand());

                // CORRECCIÓN: Cancelamos el evento para prevenir la lógica de uso del item por defecto.
                // Esto es posible porque RightClickItem sí es cancelable.
                event.setCancellationResult(InteractionResult.SUCCESS);
                event.setCanceled(true);
            }
        }
    }
}
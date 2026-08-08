package com.youn.autoreplantplus;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public class CropHarvestHandler
{
    @SubscribeEvent
    public void onBreak(BlockEvent.BreakEvent event)
    {
        if (event.getLevel().isClientSide() || !Config.enabled)
        {
            return;
        }

        Player player = event.getPlayer();
        if (player == null)
        {
            return;
        }

        BlockState state = event.getState();
        CropUtil.getCropDefinition(state).ifPresent(definition ->
        {
            if (!CropUtil.isFullyGrown(state, definition))
            {
                return;
            }

            if (!CropUtil.hasSeed(player, definition.seedItem()))
            {
                return;
            }

            BlockPos replantPos = CropUtil.getReplantPos(state, event.getPos());
            BlockState replantState = CropUtil.getReplantState(definition);
            Level level = (Level) event.getLevel();

            if (!(level instanceof ServerLevel serverLevel))
            {
                return;
            }

            serverLevel.getServer().execute(() -> tryReplant(serverLevel, player, replantPos, definition, replantState));
        });
    }

    private static void tryReplant(ServerLevel level, Player player, BlockPos replantPos,
                                   CropUtil.CropDefinition definition, BlockState replantState)
    {
        if (!player.isAlive() || !CropUtil.canReplantAt(level, replantPos, definition))
        {
            return;
        }

        if (!CropUtil.consumeSeed(player, definition.seedItem()))
        {
            return;
        }

        BlockState currentState = level.getBlockState(replantPos);
        if (currentState.isAir())
        {
            level.setBlock(replantPos, replantState, 3);
        }
        else if (currentState.is(definition.replantBlock()))
        {
            level.setBlock(replantPos, replantState, 3);
        }
    }
}

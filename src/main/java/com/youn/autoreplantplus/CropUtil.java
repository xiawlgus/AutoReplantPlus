package com.youn.autoreplantplus;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.registries.ForgeRegistries;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

public class CropUtil
{
    private static final String MINECRAFT = "minecraft";
    private static final String FARMERS_DELIGHT = "farmersdelight";

    private static final Map<Block, CropDefinition> CROPS_BY_HARVEST_BLOCK = new HashMap<>();
    private static boolean initialized = false;

    public record CropDefinition(Block harvestBlock, Block replantBlock, Item seedItem)
    {
    }

    public static void init()
    {
        if (initialized)
        {
            return;
        }
        initialized = true;

        register(MINECRAFT, "wheat", MINECRAFT, "wheat", MINECRAFT, "wheat_seeds");
        register(MINECRAFT, "carrots", MINECRAFT, "carrots", MINECRAFT, "carrot");
        register(MINECRAFT, "potatoes", MINECRAFT, "potatoes", MINECRAFT, "potato");
        register(MINECRAFT, "beetroots", MINECRAFT, "beetroots", MINECRAFT, "beetroot_seeds");

        if (ModList.get().isLoaded(FARMERS_DELIGHT))
        {
            register(FARMERS_DELIGHT, "tomatoes", FARMERS_DELIGHT, "budding_tomatoes", FARMERS_DELIGHT, "tomato_seeds");
            register(FARMERS_DELIGHT, "onions", FARMERS_DELIGHT, "onions", FARMERS_DELIGHT, "onion");
            register(FARMERS_DELIGHT, "cabbages", FARMERS_DELIGHT, "cabbages", FARMERS_DELIGHT, "cabbage_seeds");
            register(FARMERS_DELIGHT, "rice_panicles", FARMERS_DELIGHT, "rice", FARMERS_DELIGHT, "rice");
            register(FARMERS_DELIGHT, "rice", FARMERS_DELIGHT, "rice", FARMERS_DELIGHT, "rice");
        }
    }

    private static void register(String harvestNamespace, String harvestPath,
                                 String replantNamespace, String replantPath,
                                 String seedNamespace, String seedPath)
    {
        Block harvestBlock = ForgeRegistries.BLOCKS.getValue(ResourceLocation.fromNamespaceAndPath(harvestNamespace, harvestPath));
        Block replantBlock = ForgeRegistries.BLOCKS.getValue(ResourceLocation.fromNamespaceAndPath(replantNamespace, replantPath));
        Item seedItem = ForgeRegistries.ITEMS.getValue(ResourceLocation.fromNamespaceAndPath(seedNamespace, seedPath));

        if (harvestBlock != null && replantBlock != null && seedItem != null)
        {
            CROPS_BY_HARVEST_BLOCK.put(harvestBlock, new CropDefinition(harvestBlock, replantBlock, seedItem));
        }
    }

    public static Optional<CropDefinition> getCropDefinition(BlockState state)
    {
        init();
        return Optional.ofNullable(CROPS_BY_HARVEST_BLOCK.get(state.getBlock()));
    }

    public static boolean isFullyGrown(BlockState state, CropDefinition definition)
    {
        Block block = state.getBlock();
        if (block instanceof CropBlock cropBlock)
        {
            return cropBlock.isMaxAge(state);
        }

        IntegerProperty ageProperty = getAgeProperty(state);
        if (ageProperty != null)
        {
            int maxAge = getMaxAge(definition.replantBlock(), ageProperty);
            return state.getValue(ageProperty) >= maxAge;
        }

        return false;
    }

    public static BlockPos getReplantPos(BlockState state, BlockPos pos)
    {
        ResourceLocation blockId = ForgeRegistries.BLOCKS.getKey(state.getBlock());
        if (blockId != null && FARMERS_DELIGHT.equals(blockId.getNamespace()) && "rice_panicles".equals(blockId.getPath()))
        {
            return pos.below();
        }
        return pos;
    }

    public static BlockState getReplantState(CropDefinition definition)
    {
        Block replantBlock = definition.replantBlock();
        if (replantBlock instanceof CropBlock cropBlock)
        {
            return cropBlock.getStateForAge(0);
        }

        BlockState state = replantBlock.defaultBlockState();
        IntegerProperty ageProperty = getAgeProperty(state);
        if (ageProperty != null)
        {
            return state.setValue(ageProperty, 0);
        }
        return state;
    }

    public static boolean hasSeed(Player player, Item seedItem)
    {
        return player.getInventory().contains(new ItemStack(seedItem));
    }

    public static boolean consumeSeed(Player player, Item seedItem)
    {
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++)
        {
            ItemStack stack = player.getInventory().getItem(slot);
            if (stack.is(seedItem))
            {
                stack.shrink(1);
                return true;
            }
        }
        return false;
    }

    public static boolean canReplantAt(Level level, BlockPos pos, CropDefinition definition)
    {
        BlockState state = definition.replantBlock().defaultBlockState();
        return state.canSurvive(level, pos);
    }

    @Nullable
    private static IntegerProperty getAgeProperty(BlockState state)
    {
        if (state.hasProperty(BlockStateProperties.AGE_7))
        {
            return BlockStateProperties.AGE_7;
        }
        if (state.hasProperty(BlockStateProperties.AGE_3))
        {
            return BlockStateProperties.AGE_3;
        }

        for (Property<?> property : state.getProperties())
        {
            if ("age".equals(property.getName()) && property instanceof IntegerProperty integerProperty)
            {
                return integerProperty;
            }
        }
        return null;
    }

    private static int getMaxAge(Block block, IntegerProperty ageProperty)
    {
        if (block instanceof CropBlock cropBlock)
        {
            return cropBlock.getMaxAge();
        }

        return ageProperty.getPossibleValues().stream().max(Integer::compareTo).orElse(0);
    }
}

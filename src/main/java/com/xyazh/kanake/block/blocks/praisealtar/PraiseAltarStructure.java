package com.xyazh.kanake.block.blocks.praisealtar;

import com.xyazh.kanake.block.ModBlocks;
import com.xyazh.kanake.block.blocks.manatable.TileTableMono;
import net.minecraft.block.Block;
import net.minecraft.block.BlockStairs;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import javax.annotation.Nonnull;
import java.util.ArrayList;
import java.util.List;

/**
 * Geometry and validation for the praise altar's sacred stepped temple.
 *
 * <p>The structure is a three-tier ziggurat: an 11x11 stair-edged base, a 9x9
 * middle tier, and a 7x7 inlaid platform. The core and twelve pedestals stand
 * one block above the inlaid platform, so the core is reachable from all four
 * cardinal sides. Four tall floating quartz/crystal spires, a glowstone halo
 * and a central crystal crown rise above the platform.</p>
 *
 * <p>The same {@link StructureBlock} blueprint is used by structure validation
 * and by the one-click placer, so the two cannot drift apart.</p>
 */
public final class PraiseAltarStructure {
    public static final int BASE_RADIUS = 5;
    public static final int MIDDLE_RADIUS = 4;
    public static final int TOP_RADIUS = 3;
    public static final int BASE_Y = -3;
    public static final int MIDDLE_Y = -2;
    public static final int TOP_Y = -1;
    public static final int PEDESTAL_Y = 0;
    public static final int MAX_Y = 5;
    public static final int CROWN_Y = MAX_Y;
    public static final BlockPos CROWN = new BlockPos(0, CROWN_Y, 0);

    public static final BlockPos[] PEDESTALS = {
            // Inner diamond.
            new BlockPos(-1, PEDESTAL_Y, -1), new BlockPos(1, PEDESTAL_Y, -1),
            new BlockPos(-1, PEDESTAL_Y, 1), new BlockPos(1, PEDESTAL_Y, 1),
            // Cardinal ring.
            new BlockPos(-2, PEDESTAL_Y, 0), new BlockPos(2, PEDESTAL_Y, 0),
            new BlockPos(0, PEDESTAL_Y, -2), new BlockPos(0, PEDESTAL_Y, 2),
            // Outer corners.
            new BlockPos(-3, PEDESTAL_Y, -3), new BlockPos(3, PEDESTAL_Y, -3),
            new BlockPos(-3, PEDESTAL_Y, 3), new BlockPos(3, PEDESTAL_Y, 3)
    };

    private static final List<StructureBlock> BLUEPRINT = buildBlueprint();

    private PraiseAltarStructure() {
    }

    /**
     * Clamps the requested core position so the complete 11x11 footprint stays
     * inside the same chunk. This matches the chunk-safe behavior of the
     * pedestal-altar placer.
     */
    @Nonnull
    public static BlockPos alignCoreToChunk(@Nonnull BlockPos desired) {
        int chunkX = desired.getX() >> 4;
        int chunkZ = desired.getZ() >> 4;
        int minX = (chunkX << 4) + BASE_RADIUS;
        int maxX = (chunkX << 4) + 15 - BASE_RADIUS;
        int minZ = (chunkZ << 4) + BASE_RADIUS;
        int maxZ = (chunkZ << 4) + 15 - BASE_RADIUS;
        int x = Math.max(minX, Math.min(maxX, desired.getX()));
        int z = Math.max(minZ, Math.min(maxZ, desired.getZ()));
        return new BlockPos(x, desired.getY(), z);
    }

    private static List<StructureBlock> buildBlueprint() {
        List<StructureBlock> blocks = new ArrayList<>();
        buildTier(blocks, BASE_RADIUS, BASE_Y);
        buildTier(blocks, MIDDLE_RADIUS, MIDDLE_Y);
        buildTopFloor(blocks);
        for (BlockPos pedestal : PEDESTALS) {
            blocks.add(new StructureBlock(pedestal, ModBlocks.T_MONO, false));
        }
        buildFloatingSanctuary(blocks);
        // Add the core last so the placer creates its tile after the supporting
        // platform and pedestals exist.
        blocks.add(new StructureBlock(BlockPos.ORIGIN,
                ModBlocks.PRAISE_ALTAR, false));
        return blocks;
    }

    private static void buildTier(List<StructureBlock> blocks, int radius, int y) {
        for (int x = -radius; x <= radius; ++x) {
            for (int z = -radius; z <= radius; ++z) {
                BlockPos offset = new BlockPos(x, y, z);
                boolean edge = Math.abs(x) == radius || Math.abs(z) == radius;
                if (!edge) {
                    blocks.add(new StructureBlock(offset, Blocks.QUARTZ_BLOCK, false));
                } else if (Math.abs(x) == radius && Math.abs(z) == radius) {
                    blocks.add(new StructureBlock(offset, cornerCrystal(x, z), false));
                } else if (x == 0 || z == 0) {
                    blocks.add(new StructureBlock(offset, Blocks.GLOWSTONE, false));
                } else {
                    blocks.add(new StructureBlock(offset, Blocks.QUARTZ_STAIRS, true));
                }
            }
        }
    }

    private static void buildTopFloor(List<StructureBlock> blocks) {
        for (int x = -TOP_RADIUS; x <= TOP_RADIUS; ++x) {
            for (int z = -TOP_RADIUS; z <= TOP_RADIUS; ++z) {
                BlockPos offset = new BlockPos(x, TOP_Y, z);
                boolean cardinalAdjacent = (Math.abs(x) == 1 && z == 0)
                        || (x == 0 && Math.abs(z) == 1);
                boolean diagonalInlay = Math.abs(x) == 2 && Math.abs(z) == 2;
                boolean glassInlay = (Math.abs(x) == 2 && Math.abs(z) == 1)
                        || (Math.abs(x) == 1 && Math.abs(z) == 2);
                Block block = Blocks.QUARTZ_BLOCK;
                if (cardinalAdjacent || diagonalInlay) {
                    block = Blocks.GLOWSTONE;
                } else if (glassInlay) {
                    block = Blocks.GLASS;
                }
                blocks.add(new StructureBlock(offset, block, false));
            }
        }
    }

    private static Block cornerCrystal(int x, int z) {
        // The two diagonal corners on one diagonal are the magic crystal
        // blocks; the other two use pure crystal. Neither the base harmonium
        // crystal block nor the blood crystal block is used by this structure.
        if ((x < 0 && z > 0) || (x > 0 && z < 0)) {
            return ModBlocks.HARMONIUM_CRYSTAL_MAGIC_BLOCK;
        }
        return ModBlocks.HARMONIUM_CRYSTAL_PURE_BLOCK;
    }


    private static void buildFloatingSanctuary(List<StructureBlock> blocks) {
        int[][] corners = {
                {-MIDDLE_RADIUS, -MIDDLE_RADIUS},
                {MIDDLE_RADIUS, -MIDDLE_RADIUS},
                {-MIDDLE_RADIUS, MIDDLE_RADIUS},
                {MIDDLE_RADIUS, MIDDLE_RADIUS}
        };
        for (int[] corner : corners) {
            int x = corner[0];
            int z = corner[1];
            blocks.add(new StructureBlock(new BlockPos(x, 1, z),
                    Blocks.QUARTZ_BLOCK, false));
            blocks.add(new StructureBlock(new BlockPos(x, 2, z),
                    Blocks.QUARTZ_BLOCK, false));
            blocks.add(new StructureBlock(new BlockPos(x, 3, z),
                    Blocks.QUARTZ_BLOCK, false));
            blocks.add(new StructureBlock(new BlockPos(x, 4, z),
                    cornerCrystal(x, z), false));
            blocks.add(new StructureBlock(new BlockPos(x, 5, z),
                    Blocks.GLOWSTONE, false));
        }

        int[][] cardinalTwo = {
                {-2, 0}, {2, 0}, {0, -2}, {0, 2}
        };
        int[][] diagonalTwo = {
                {-2, -2}, {-2, 2}, {2, -2}, {2, 2}
        };
        for (int[] point : cardinalTwo) {
            int x = point[0];
            int z = point[1];
            blocks.add(new StructureBlock(new BlockPos(x, 3, z),
                    Blocks.GLOWSTONE, false));
            blocks.add(new StructureBlock(new BlockPos(x, 4, z),
                    Blocks.GLOWSTONE, false));
        }
        for (int[] point : diagonalTwo) {
            blocks.add(new StructureBlock(new BlockPos(point[0], 3, point[1]),
                    ModBlocks.HARMONIUM_CRYSTAL_PURE_BLOCK, false));
        }

        // Floating arms of the crown ring.
        blocks.add(new StructureBlock(new BlockPos(-3, 4, 0),
                Blocks.QUARTZ_BLOCK, false));
        blocks.add(new StructureBlock(new BlockPos(3, 4, 0),
                Blocks.QUARTZ_BLOCK, false));
        blocks.add(new StructureBlock(new BlockPos(0, 4, -3),
                Blocks.QUARTZ_BLOCK, false));
        blocks.add(new StructureBlock(new BlockPos(0, 4, 3),
                Blocks.QUARTZ_BLOCK, false));

        // Small upper halo and the central crown.
        int[][] upperHalo = {{-1, 0}, {1, 0}, {0, -1}, {0, 1}};
        for (int[] point : upperHalo) {
            blocks.add(new StructureBlock(new BlockPos(point[0], 5, point[1]),
                    Blocks.GLOWSTONE, false));
        }
        blocks.add(new StructureBlock(new BlockPos(0, 4, 0),
                ModBlocks.HARMONIUM_CRYSTAL_PURE_BLOCK, false));
        blocks.add(new StructureBlock(CROWN,
                ModBlocks.HARMONIUM_CRYSTAL_MAGIC_BLOCK, false));
    }


    public static boolean isFormed(@Nonnull World world, @Nonnull BlockPos corePos) {
        if (!world.isBlockLoaded(corePos)
                || world.getBlockState(corePos).getBlock() != ModBlocks.PRAISE_ALTAR) {
            return false;
        }
        for (StructureBlock part : BLUEPRINT) {
            if (!isInsideCoreChunk(corePos, part.offset)
                    || world.getBlockState(corePos.add(part.offset)).getBlock() != part.block) {
                return false;
            }
        }
        return true;
    }

    public static boolean canPlace(@Nonnull World world, @Nonnull BlockPos corePos) {
        for (StructureBlock part : BLUEPRINT) {
            if (!isInsideCoreChunk(corePos, part.offset)
                    || !isReplaceable(world, corePos.add(part.offset))) {
                return false;
            }
        }
        return true;
    }

    private static boolean isInsideCoreChunk(@Nonnull BlockPos corePos,
                                             @Nonnull BlockPos offset) {
        int x = corePos.getX() + offset.getX();
        int z = corePos.getZ() + offset.getZ();
        return (x >> 4) == (corePos.getX() >> 4)
                && (z >> 4) == (corePos.getZ() >> 4);
    }

    public static void place(@Nonnull World world, @Nonnull BlockPos corePos) {
        for (StructureBlock part : BLUEPRINT) {
            world.setBlockState(corePos.add(part.offset), stateFor(part), 3);
        }
        for (BlockPos offset : PEDESTALS) {
            TileEntity pedestalTile = world.getTileEntity(corePos.add(offset));
            if (pedestalTile instanceof TileTableMono) {
                ((TileTableMono) pedestalTile).coreBlockPos = corePos;
            }
        }
        TileEntity coreTile = world.getTileEntity(corePos);
        if (coreTile instanceof TilePraiseAltar) {
            ((TilePraiseAltar) coreTile).refreshStructure();
        }
    }

    private static IBlockState stateFor(StructureBlock part) {
        if (part.stairs) {
            return stairsState(part.offset.getX(), part.offset.getZ());
        }
        return part.block.getDefaultState();
    }

    private static IBlockState stairsState(int x, int z) {
        EnumFacing facing;
        if (Math.abs(x) >= Math.abs(z)) {
            facing = x < 0 ? EnumFacing.WEST : EnumFacing.EAST;
        } else {
            facing = z < 0 ? EnumFacing.NORTH : EnumFacing.SOUTH;
        }
        return Blocks.QUARTZ_STAIRS.getDefaultState()
                .withProperty(BlockStairs.FACING, facing);
    }

    public static TileTableMono getPedestal(@Nonnull World world, @Nonnull BlockPos pos) {
        TileEntity tileEntity = world.getTileEntity(pos);
        return tileEntity instanceof TileTableMono ? (TileTableMono) tileEntity : null;
    }

    public static boolean isPedestal(@Nonnull World world, @Nonnull BlockPos pos) {
        return world.getTileEntity(pos) instanceof TileTableMono;
    }

    private static boolean isReplaceable(World world, BlockPos pos) {
        IBlockState state = world.getBlockState(pos);
        return state.getBlock().isAir(state, world, pos)
                || state.getBlock().isReplaceable(world, pos);
    }

    private static final class StructureBlock {
        private final BlockPos offset;
        private final Block block;
        private final boolean stairs;

        private StructureBlock(BlockPos offset, Block block, boolean stairs) {
            this.offset = offset;
            this.block = block;
            this.stairs = stairs;
        }
    }
}


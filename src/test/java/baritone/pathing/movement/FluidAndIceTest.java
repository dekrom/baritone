/*
 * This file is part of Baritone.
 *
 * Baritone is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Lesser General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * Baritone is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU Lesser General Public License for more details.
 *
 * You should have received a copy of the GNU Lesser General Public License
 * along with Baritone.  If not, see <https://www.gnu.org/licenses/>.
 */

package baritone.pathing.movement;

import baritone.pathing.precompute.Ternary;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BrittleIceBlock;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.FluidState;
import org.junit.BeforeClass;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class FluidAndIceTest {

    @BeforeClass
    public static void bootstrap() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    private static BlockState fluid(Block block, int level) {
        return block.defaultBlockState().setValue(LiquidBlock.LEVEL, level);
    }

    @Test
    public void everyLevelIsStillTheSameLiquid() {
        for (int level = 0; level <= 15; level++) {
            assertTrue(MovementHelper.isWater(fluid(Blocks.WATER, level)));
            assertFalse(MovementHelper.isLava(fluid(Blocks.WATER, level)));
            assertTrue(MovementHelper.isLava(fluid(Blocks.LAVA, level)));
            assertFalse(MovementHelper.isWater(fluid(Blocks.LAVA, level)));
        }
        assertTrue(MovementHelper.isWater(Blocks.QUARTZ_SLAB.defaultBlockState().setValue(BlockStateProperties.WATERLOGGED, true)));
        assertFalse(MovementHelper.isWater(Blocks.AIR.defaultBlockState()));
    }

    @Test
    public void onlyLevelZeroIsASource() {
        for (int level = 0; level <= 15; level++) {
            FluidState state = fluid(Blocks.WATER, level).getFluidState();
            assertEquals(level == 0, state.isSource());
            // sources and falling water fill the block, everything else is a flow you can't walk through
            assertEquals(level == 0 || level >= 8 ? 8 : 8 - level, state.getType().getAmount(state));
        }
    }

    @Test
    public void crystalsAndIciclesAreInTheWayAndNoFloor() {
        for (Block block : new Block[]{Blocks.ICE_CRYSTAL, Blocks.ICICLE, Blocks.POINTED_DRIPSTONE, Blocks.AMETHYST_CLUSTER}) {
            assertEquals(Ternary.NO, MovementHelper.canWalkThroughBlockState(block.defaultBlockState()));
            assertEquals(Ternary.NO, MovementHelper.canWalkOnBlockState(block.defaultBlockState()));
        }
    }

    @Test
    public void brittleIceHoldsUntilItsLastStage() {
        for (int age = 0; age <= BrittleIceBlock.MAX_AGE; age++) {
            BlockState state = Blocks.BRITTLE_ICE.defaultBlockState().setValue(BrittleIceBlock.AGE, age);
            assertEquals(age == BrittleIceBlock.MAX_AGE ? Ternary.NO : Ternary.YES, MovementHelper.canWalkOnBlockState(state));
        }
    }
}

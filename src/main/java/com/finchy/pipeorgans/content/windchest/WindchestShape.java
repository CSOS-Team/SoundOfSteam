package com.finchy.pipeorgans.content.windchest;

import net.minecraft.core.Direction;
import net.minecraft.util.StringRepresentable;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public enum WindchestShape implements StringRepresentable {
    // the end of a line of windchests
    END("end") {
        @Override
        public @Nullable Direction outDirection(Direction facing) {
            return null;
        }
    },
    
    // straight line in the middle of a line of windchests
    STRAIGHT("straight") {
        @Override
        public Direction outDirection(Direction facing) {
            return facing.getOpposite();
        }
    },
    
    // corners
    // bend A will always point up, unless the windchest's FACING property is:
    //      up: bend A points north
    //      down: bend A points south
    // the other "bend" states proceed clockwise around the direction of the windchest's FACING property
    // i.e. if you take the windchest's FACING direction to be "into the screen", then:
    //       ^ A
    //   <D  X  B>
    //       ⌄ C
    BEND_A("bend_a") {
        @Override
        public Direction outDirection(Direction facing) {
            return switch (facing) {
                case UP -> Direction.NORTH;
                case DOWN -> Direction.SOUTH;
                default -> Direction.UP;
            };
        }
    },
    BEND_B("bend_b") {
        @Override
        public Direction outDirection(Direction facing) {
            return switch (facing) {
                case UP, DOWN -> Direction.WEST;
                default -> facing.getClockWise();
            };
        }
    },
    BEND_C("bend_c") {
        @Override
        public Direction outDirection(Direction facing) {
            return switch (facing) {
                case UP -> Direction.SOUTH;
                case DOWN -> Direction.NORTH;
                default -> Direction.DOWN;
            };
        }
    },
    BEND_D("bend_d") {
        @Override
        public Direction outDirection(Direction facing) {
            return switch (facing) {
                case UP, DOWN -> Direction.EAST;
                default -> facing.getCounterClockWise();
            };
        }
    };

    private final String name;
    WindchestShape(String name) {
        this.name = name;
    }

    @Override
    public @NotNull String getSerializedName() {
        return name;
    }
    
    public abstract @Nullable Direction outDirection(Direction facing);
}

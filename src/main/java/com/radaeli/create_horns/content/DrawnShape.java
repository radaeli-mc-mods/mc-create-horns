package com.radaeli.create_horns.content;

import java.util.ArrayList;
import java.util.List;

import it.unimi.dsi.fastutil.doubles.DoubleList;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * An outline that is aimed at like any other but drawn with lines of its own. Shapes are made of upright boxes, which
 * can only step along a part that rests at a slope; its lines can follow it.
 */
public final class DrawnShape extends VoxelShape {
    private final VoxelShape boxes;
    /** From x, y, z to x, y, z. */
    private final List<double[]> lines;

    private DrawnShape(VoxelShape boxes, List<double[]> lines) {
        super(boxes.shape);
        this.boxes = boxes;
        this.lines = lines;
    }

    /**
     * @param boxes what can be aimed at
     * @param upright drawn as it is
     * @param tilted drawn turned about the axis of a north-facing horn
     */
    public static VoxelShape of(VoxelShape boxes, VoxelShape upright, VoxelShape tilted, double degrees) {
        List<double[]> lines = new ArrayList<>();
        upright.forAllEdges((x1, y1, z1, x2, y2, z2) -> lines.add(new double[] {x1, y1, z1, x2, y2, z2}));
        double cos = Math.cos(Math.toRadians(degrees)), sin = Math.sin(Math.toRadians(degrees));
        tilted.forAllEdges((x1, y1, z1, x2, y2, z2) -> lines.add(new double[] {
                0.5 + (x1 - 0.5) * cos - (y1 - 0.5) * sin, 0.5 + (x1 - 0.5) * sin + (y1 - 0.5) * cos, z1,
                0.5 + (x2 - 0.5) * cos - (y2 - 0.5) * sin, 0.5 + (x2 - 0.5) * sin + (y2 - 0.5) * cos, z2}));
        return new DrawnShape(boxes, lines);
    }

    /** The same lines around boxes that already face {@code facing}. */
    VoxelShape facing(VoxelShape boxes, Direction facing) {
        return new DrawnShape(boxes, lines.stream().map(line -> {
            double[] a = HornShapes.transform(line[0], line[1], line[2], facing);
            double[] b = HornShapes.transform(line[3], line[4], line[5], facing);
            return new double[] {a[0], a[1], a[2], b[0], b[1], b[2]};
        }).toList());
    }

    @Override
    public DoubleList getCoords(Direction.Axis axis) {
        return boxes.getCoords(axis);
    }

    @Override
    public void forAllEdges(Shapes.DoubleLineConsumer consumer) {
        for (double[] line : lines) consumer.consume(line[0], line[1], line[2], line[3], line[4], line[5]);
    }
}

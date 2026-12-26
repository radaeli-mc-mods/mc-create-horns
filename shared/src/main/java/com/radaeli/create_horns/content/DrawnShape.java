package com.radaeli.create_horns.content;

import java.util.ArrayList;
import java.util.List;

import it.unimi.dsi.fastutil.doubles.DoubleList;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * An outline that is aimed at like any other but drawn with lines of its own, for parts that turn away from their boxes.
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
     * @param drawn the shape whose edges are drawn
     */
    public static VoxelShape of(VoxelShape boxes, VoxelShape drawn) {
        List<double[]> lines = new ArrayList<>();
        drawn.forAllEdges((x1, y1, z1, x2, y2, z2) -> lines.add(new double[] {x1, y1, z1, x2, y2, z2}));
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

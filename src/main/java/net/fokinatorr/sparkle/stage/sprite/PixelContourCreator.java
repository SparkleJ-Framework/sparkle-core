package net.fokinatorr.sparkle.stage.sprite;

import lombok.experimental.UtilityClass;
import net.fokinatorr.sparkle.graphics.ARGB;
import net.fokinatorr.sparkle.graphics.PixelReader;
import net.fokinatorr.sparkle.phys2d.Point2D;

import java.awt.Shape;
import java.awt.geom.Path2D;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Outlines a {@link PixelReader}'s contents with a {@link java.awt.Shape}.
 */
@UtilityClass
class PixelContourCreator {

    /**
     * Offsets from a point to its neighbors.
     */
    private static final int[]
            dx = {-1,  0,  1, -1, 1, -1, 0, 1},
            dy = {-1, -1, -1,  0, 0,  1, 1, 1};

    /**
     * Outlines the given image's contents with a {@link Shape} instance.
     * @param reader the pixel source
     */
    public Shape createEdgeContour(PixelReader reader) {
        Set<Point2D> allPixels = collectOpaquePixels(reader);
        if (allPixels.isEmpty()) return new Path2D.Double();
        Set<Point2D> edgePixels = filterEdgePixels(allPixels);

        return createPathFromPoints(edgePixels);
    }

    private Set<Point2D> filterEdgePixels(Set<Point2D> allPixels) {
        Set<Point2D> result = new HashSet<>();
        for (Point2D pixel : allPixels) {
            if (isNotInteriorPixel(allPixels, pixel)) {
                result.add(pixel);
            }
        }
        return result;
    }

    private Set<Point2D> collectOpaquePixels(PixelReader reader) {
        Set<Point2D> result = new HashSet<>();
        for (int x = 0; x < reader.getWidth(); x++) {
            for (int y = 0; y < reader.getHeight(); y++) {
                int color = reader.getARGB(x, y);
                if (ARGB.alpha(color) != 0) {
                    result.add(new Point2D(x, y));
                }
            }
        }
        return result;
    }

    private boolean isNotInteriorPixel(Set<Point2D> allPixels, Point2D pixel) {
        for (int i = 0; i < 8; i++) {
            if (!allPixels.contains(pixel.translate(dx[i], dy[i]))) {
                return true;
            }
        }
        return false;
    }

    private Shape createPathFromPoints(Set<Point2D> edgePixels) {
        if (edgePixels.isEmpty()) return new Path2D.Double();

        Point2D sum = edgePixels.stream().reduce(Point2D.ZERO, Point2D::translate);
        Point2D center = new Point2D(sum.x() / edgePixels.size(), sum.y() / edgePixels.size());
        List<Point2D> sorted = new ArrayList<>(edgePixels);

        sorted.sort((p1, p2) -> {
            double angle1 = Math.atan2(p1.y() - center.y(), p1.x() - center.x());
            double angle2 = Math.atan2(p2.y() - center.y(), p2.x() - center.x());
            return Double.compare(angle1, angle2);
        });

        Path2D.Double path = new Path2D.Double();
        path.moveTo(sorted.getFirst().x(), sorted.getFirst().y());

        for (int i = 1; i < sorted.size(); i++) {
            path.lineTo(sorted.get(i).x(), sorted.get(i).y());
        }
        path.closePath();

        return path;
    }
}

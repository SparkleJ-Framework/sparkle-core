package net.fokinatorr.sparkle.graphics.impl.gl.element;

import it.unimi.dsi.fastutil.doubles.DoubleArrayList;
import it.unimi.dsi.fastutil.doubles.DoubleList;
import it.unimi.dsi.fastutil.floats.FloatArrayList;
import it.unimi.dsi.fastutil.floats.FloatList;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.ints.IntList;
import it.unimi.dsi.fastutil.objects.Object2IntMap;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.experimental.NonFinal;
import org.poly2tri.Poly2Tri;
import org.poly2tri.geometry.polygon.Polygon;
import org.poly2tri.geometry.polygon.PolygonPoint;
import org.poly2tri.geometry.primitives.Point;
import net.fokinatorr.sparkle.context.AppContext;
import net.fokinatorr.sparkle.graphics.impl.gl.OpenGLContext;
import net.fokinatorr.sparkle.util.Mth;
import net.fokinatorr.sparkle.util.NonThrowingAutoCloseable;

import java.awt.*;
import java.awt.geom.PathIterator;
import java.lang.ref.Cleaner;
import java.util.*;
import java.util.List;

import static java.awt.geom.PathIterator.*;
import static java.awt.geom.PathIterator.SEG_CLOSE;
import static java.awt.geom.PathIterator.SEG_QUADTO;
import static org.lwjgl.opengl.GL30.*;

/**
 * A storage for commonly used vertex arrays.
 */
@FieldDefaults(makeFinal = true, level = AccessLevel.PRIVATE)
@RequiredArgsConstructor
public class GLVertexArrayCache implements NonThrowingAutoCloseable {
    // Note: org.joml.Math has faster and precise enough for rendering trigonometric functions than java.lang.Math, so we're using it here

    /**
     * render mode: DrawElements(TRIANGLES,..)
     */
    @Getter(lazy = true, value = AccessLevel.PRIVATE)
    GLVertexArray unitRect = makeUnitRect();
    /**
     * render mode: DrawElements(TRIANGLES,..)
     */
    @Getter(lazy = true, value = AccessLevel.PRIVATE)
    GLVertexArray unitImg = makeUnitImg();

    /**
     * render mode: DrawArrays(TRIANGLE_FAN,..)
     */
    @Getter(lazy = true, value = AccessLevel.PRIVATE)
    GLVertexArray unitOval = makeUnitOval();

    /**
     * render mode: DrawArrays(LINE_STRIP,..)
     */
    @Getter(lazy = true, value = AccessLevel.PRIVATE)
    GLVertexArray unitLine = makeUnitLine();

    Map<Shape, List<GLVertexArray>> triangles = new WeakHashMap<>();
    Map<Shape, List<GLVertexArray>> outlines = new WeakHashMap<>();
    Set<Cleaner.Cleanable> vaDeleters = new HashSet<>();
    AppContext appContext;
    OpenGLContext glContext;


    @NonFinal
    boolean closed;

    /**
     * Returns a rectangle vertex array with the specified position and size.
     *
     * @param x the origin X coordinate
     * @param y the origin Y coordinate
     * @param w the width
     * @param h the height
     * @return a rectangle VAO
     */
    public GLTransformedVertexArray rect(float x, float y, float w, float h) {
        ensureOpen();
        GLTransformedVertexArray result = new GLTransformedVertexArray(getUnitRect());
        result.getInternTransform()
                .scaleXY(w, h)
                .translate(x / w, y / h, 0);
        return result;
    }

    /**
     * Returns a rectangle vertex array with the specified position and size for rendering images.
     *
     * @param x the origin X coordinate
     * @param y the origin Y coordinate
     * @param w the width
     * @param h the height
     * @return a rectangle VAO for images
     */
    public GLTransformedVertexArray rectImg(float x, float y, float w, float h) {
        ensureOpen();
        GLTransformedVertexArray result = new GLTransformedVertexArray(getUnitImg());
        result.getInternTransform()
                .scaleXY(w, h)
                .translate(x / w, y / h, 0);
        return result;
    }

    /**
     * Returns an ellipse vertex array enclosed by a rectangle with the specified position and size.
     *
     * @param x the enclosing rectangle's origin X coordinate
     * @param y the origin Y coordinate
     * @param w the width
     * @param h the height
     * @return an ellipse VAO
     */
    public GLTransformedVertexArray oval(float x, float y, float w, float h) {
        ensureOpen();
        GLTransformedVertexArray result = new GLTransformedVertexArray(getUnitOval());
        result.getInternTransform()
                .scaleXY(w, h)
                .translate(x / w, y / h, 0);
        return result;
    }


    /**
     * Returns a line vertex array between the specified positions.
     *
     * @param x1 the first position X coordinate
     * @param y1 the first position Y coordinate
     * @param x2 the second position X coordinate
     * @param y2 the second position Y coordinate
     * @return a line VAO
     */
    public GLTransformedVertexArray line(float x1, float y1, float x2, float y2) {
        ensureOpen();
        glContext.makeCurrent();
        GLTransformedVertexArray result = new GLTransformedVertexArray(getUnitLine());
        float dist = x2 - x1;
        result.getInternTransform()
                .scaleXY(dist, 1)
                .rotateZ((float) org.joml.Math.atan2((double) y2 - y1, dist))
                .translate(x1 / dist, y1, 0);
        return result;
    }

    /**
     * Returns vertex arrays for each subpath of the given {@link Shape} for filling operations.
     * <p>For shapes with a united path, the returned list is a singleton.
     *
     * @param shape the shape
     * @return VAOs for the given shape, triangulated
     * @throws NullPointerException if any argument is {@code null}
     */
    public List<GLTransformedVertexArray> triangulate(Shape shape) {
        ensureOpen();
        Objects.requireNonNull(shape, "shape");
        return triangles.computeIfAbsent(shape, _ -> {
                    List<GLVertexArray> results = new LinkedList<>();
                    // Convert Shape to vertices & triangulate
                    for (DoubleList path : shapeToVertices(shape)) {
                        // shapeToVertices size is always a multiple of 3
                        List<PolygonPoint> points = new LinkedList<>();
                        for (int i = 0; i < path.size(); i += 3) {
                            points.add(new PolygonPoint(
                                    path.getDouble(i),
                                    path.getDouble(i + 1),
                                    path.getDouble(i + 2)
                            ));
                        }
                        Polygon polygon = new Polygon(points);
                        Poly2Tri.triangulate(polygon);

                        FloatList vertices = new FloatArrayList();
                        IntList indices = new IntArrayList();
                        Object2IntMap<Point> pointIndex = new Object2IntOpenHashMap<>();
                        for (var triangle : polygon.getTriangles()) {
                            for (var point : triangle.points) {
                                indices.add(pointIndex.computeIfAbsent(point, _ -> {
                                    int result = vertices.size() / 3;
                                    vertices.add((float) point.getX());
                                    vertices.add((float) point.getY());
                                    vertices.add((float) point.getZ());
                                    return result;
                                }));
                            }
                        }
                        if (!vertices.isEmpty()) {
                            glContext.makeCurrent();
                            results.add(registerCleanup(new GLVertexArray(vertices, indices, false)));
                        }
                    }
                    return Collections.unmodifiableList(results);
                })
                .stream()
                .map(GLTransformedVertexArray::new)
                .toList();
    }

    /**
     * Returns path vertex arrays for each subpath of the given {@link Shape} for stroking operations.
     * <p>For shapes with a united path, the returned list is a singleton.
     *
     * @param shape the shape
     * @return VAOs for the given shape, representing outlines
     * @throws NullPointerException if any argument is {@code null}
     */
    public List<GLTransformedVertexArray> outline(Shape shape) {
        ensureOpen();
        Objects.requireNonNull(shape, "shape");
        return outlines.computeIfAbsent(shape, _ -> {
                    List<GLVertexArray> results = new LinkedList<>();
                    // Convert Shape to vertices & triangulate
                    for (DoubleList path : shapeToVertices(shape)) {
                        if (!path.isEmpty()) {
                            FloatList floatPath = new FloatArrayList(path.size());
                            path.forEach((double v) -> floatPath.add((float) v));
                            glContext.makeCurrent();
                            results.add(registerCleanup(new GLVertexArray(floatPath, false)));
                        }
                    }
                    return Collections.unmodifiableList(results);
                })
                .stream()
                .map(GLTransformedVertexArray::new)
                .toList();
    }

    /**
     * {@inheritDoc}
     * <p>After calling this method, this VAO cache must not be used.
     * Idempotent.
     */
    @Override
    public void close() {
        if (!closed) {
            glContext.makeCurrent();
            getUnitRect().close();
            getUnitImg().close();
            getUnitOval().close();
            getUnitLine().close();
            triangles.values().forEach(glVertexArrays -> glVertexArrays.forEach(GLVertexArray::close));
            triangles.clear();
            outlines.values().forEach(glVertexArrays -> glVertexArrays.forEach(GLVertexArray::close));
            outlines.clear();
            vaDeleters.forEach(Cleaner.Cleanable::clean); // unregister cleaning actions since VAOs already closed
            vaDeleters.clear();
            closed = true;
        }
    }


    // Private impl

    private void ensureOpen() {
        if (closed) {
            throw new IllegalStateException("VAO cache is closed");
        }
    }

    private static List<DoubleList> shapeToVertices(Shape shape) {
        PathIterator itr = shape.getPathIterator(null);
        List<DoubleList> paths = new LinkedList<>();
        DoubleList currentVertices = null;

        double lastX = 0, lastY = 0;
        double[] coords = new double[6];

        loop:
        while (!itr.isDone()) {
            switch (itr.currentSegment(coords)) {
                case SEG_MOVETO -> {
                    if (currentVertices != null) {
                        paths.add(currentVertices);
                    }
                    currentVertices = new DoubleArrayList();
                    currentVertices.add(lastX = coords[0]);
                    currentVertices.add(lastY = coords[1]);
                    currentVertices.add(0);
                }
                case SEG_LINETO -> {
                    if (currentVertices == null) {
                        currentVertices = new DoubleArrayList();
                    }
                    currentVertices.add(lastX = coords[0]);
                    currentVertices.add(lastY = coords[1]);
                    currentVertices.add(0);
                }
                case SEG_CUBICTO -> {
                    if (currentVertices == null) {
                        currentVertices = new DoubleArrayList();
                    }
                    cubicToVertices(
                            currentVertices,
                            lastX, lastY,
                            coords[0], coords[1],
                            coords[2], coords[3],
                            coords[4], coords[5]
                    );
                    lastX = coords[4];
                    lastY = coords[5];
                }
                case SEG_QUADTO -> {
                    if (currentVertices == null) {
                        currentVertices = new DoubleArrayList();
                    }
                    quadToVertices(
                            currentVertices,
                            lastX, lastY,
                            coords[0], coords[1],
                            coords[2], coords[3]
                    );
                    lastX = coords[2];
                    lastY = coords[3];
                }
                case SEG_CLOSE -> {
                    if (currentVertices == null) {
                        currentVertices = new DoubleArrayList();
                    }
                    break loop;
                }
            }
            itr.next();
        }

        if (currentVertices != null) {
            paths.add(currentVertices);
        }
        return paths;
    }

    /**
     * Converts a cubic curve into vertices suitable for OpenGL.
     *
     * @param dest the destination vertex list
     * @param x0   the current X
     * @param y0   the current Y
     * @param x1   the first control X
     * @param y1   the first control Y
     * @param x2   the second control X
     * @param y2   the second control Y
     * @param x3   the third control X
     * @param y3   the third control Y
     */
    private static void cubicToVertices(
            DoubleList dest,
            double x0, double y0,
            double x1, double y1,
            double x2, double y2,
            double x3, double y3
    ) {
        for (double t = 0; t <= 1; t += 0.05) { // TODO adjust step size?
            dest.add(Mth.cubicCurve(t, x0, x1, x2, x3));
            dest.add(Mth.cubicCurve(t, y0, y1, y2, y3));
            dest.add(0);
        }
    }

    /**
     * Converts a quadratic curve into vertices suitable for OpenGL.
     *
     * @param dest the destination vertex list
     * @param x0   the current X
     * @param y0   the current Y
     * @param x1   the first control X
     * @param y1   the first control Y
     * @param x2   the second control X
     * @param y2   the second control Y
     */
    private static void quadToVertices(
            DoubleList dest,
            double x0, double y0,
            double x1, double y1,
            double x2, double y2
    ) {
        for (double t = 0; t <= 1; t += 0.05) { // TODO adjust step size?
            dest.add((float) Mth.quadCurve(t, x0, x1, x2));
            dest.add((float) Mth.quadCurve(t, y0, y1, y2));
            dest.add(0);
        }
    }

    private GLVertexArray registerCleanup(GLVertexArray va) {
        Cleaner cleaner = appContext.get(Cleaner.class);
        int vao = va.getVao();
        int vbo = va.getVbo();
        int ebo = va.getEbo();
        vaDeleters.add(cleaner.register(va, () -> {
            if (!glContext.isClosed()) { // Need to check since cleaning action may run after context closing
                glContext.makeCurrent();
                glDeleteVertexArrays(vao);
                glDeleteBuffers(vbo);
                if (ebo > 0) glDeleteBuffers(ebo);
            }
        }));
        return va;
    }

    // Below methods are only for Lombok purposes, do not call them

    private GLVertexArray makeUnitRect() {
        glContext.makeCurrent();
        return new GLVertexArray(
                new float[]{
//                      x  y  z
                        0, 0, 0,
                        0, 1, 0,
                        1, 1, 0,
                        1, 0, 0
                },
                new int[]{
                        0, 1, 2, // ΔABC
                        0, 2, 3  // ΔADC
                },
                false
        );
    }

    private GLVertexArray makeUnitOval() {
        glContext.makeCurrent();
        int segments = 32;
        FloatList vertices = new FloatArrayList(segments * 3);

        for (int i = 0; i <= segments; i++) {
            double theta = Math.TAU * i / segments;
            float x = (float) org.joml.Math.cos(theta) * 0.5f + 0.5f;
            float y = (float) org.joml.Math.sin(theta) * 0.5f + 0.5f;
            vertices.add(x);
            vertices.add(y);
            vertices.add(0);
        }

        return new GLVertexArray(vertices, false);
    }


    private GLVertexArray makeUnitImg() {
        glContext.makeCurrent();
        return new GLVertexArray(
                new float[]{
//                      x  y  z  u  v
                        0, 0, 0, 0, 1,
                        0, 1, 0, 0, 0,
                        1, 1, 0, 1, 0,
                        1, 0, 0, 1, 1
                },
                new int[]{
                        0, 1, 2, // ΔABC
                        0, 2, 3  // ΔADC
                },
                true
        );
    }

    private GLVertexArray makeUnitLine() {
        glContext.makeCurrent();
        return new GLVertexArray(
                new float[]{
//                      x  y  z
                        0, 0, 0,
                        1, 0, 0
                },
                false
        );
    }

}

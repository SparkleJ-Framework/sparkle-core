package ru.fokinatorr.sparkle.graphics.impl.gl;

import it.unimi.dsi.fastutil.floats.*;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL46;
import ru.fokinatorr.sparkle.effect.graphics.GraphicEffect;
import ru.fokinatorr.sparkle.effect.graphics.GraphicEffectMap;
import ru.fokinatorr.sparkle.graphics.ARGB;
import ru.fokinatorr.sparkle.graphics.BlendMode;
import ru.fokinatorr.sparkle.graphics.PixelReader;
import ru.fokinatorr.sparkle.graphics.image.Image;
import ru.fokinatorr.sparkle.graphics.impl.GraphicsState;
import ru.fokinatorr.sparkle.graphics.impl.RenderCanvasExt;
import ru.fokinatorr.sparkle.graphics.impl.gl.shader.GLShaderProgram;
import ru.fokinatorr.sparkle.graphics.impl.gl.shader.ShaderType;
import ru.fokinatorr.sparkle.graphics.render.RenderCanvas;
import ru.fokinatorr.sparkle.graphics.render.framebuffer.Framebuffer;

import java.awt.*;
import java.awt.geom.Area;
import java.awt.geom.PathIterator;
import java.nio.ByteBuffer;
import java.nio.FloatBuffer;
import java.util.*;

import static lombok.AccessLevel.PROTECTED;
import static org.lwjgl.opengl.GL46.*;
import static org.lwjgl.system.MemoryUtil.*;
import static ru.fokinatorr.sparkle.graphics.impl.gl.ShaderLoader.loadShader;

import ru.fokinatorr.sparkle.phys2d.Point2D;

/**
 * An OpenGL render canvas that accepts {@link GLFramebuffer}s.
 */
@FieldDefaults(level = PROTECTED)
public class GLRenderCanvas implements RenderCanvasExt {

    final OpenGLContext parent;
    final Set<Image> autoLoadImages;

    final Deque<GraphicsState> stateStack = new LinkedList<>(); // Funny how Stack was effectively replaced with Deque
    GraphicsState currentState = new GraphicsState();

    final GLShaderProgram strokeShader;
    final GLShaderProgram fillShader;
    final GLShaderProgram imageShader;

    final Map<Image, Integer> textures = new WeakHashMap<>();
    GLFramebuffer fb;

    boolean closed;


    public GLRenderCanvas(OpenGLContext parent, Set<Image> autoLoadImages) {
        this.parent = parent;
        this.autoLoadImages = autoLoadImages;

        parent.makeCurrent();
        strokeShader = GLShaderProgram.compile(Map.of(
                ShaderType.VERTEX, loadShader("stroke.vert.glsl"),
                ShaderType.FRAGMENT, loadShader("stroke.frag.glsl")
        ));
        fillShader = GLShaderProgram.compile(Map.of(
                ShaderType.VERTEX, loadShader("fill.vert.glsl"),
                ShaderType.FRAGMENT, loadShader("fill.frag.glsl")
        ));
        imageShader = GLShaderProgram.compile(Map.of(
                ShaderType.VERTEX, loadShader("image.vert.glsl"),
                ShaderType.FRAGMENT, loadShader("image.frag.glsl")
        ));
    }

    // <editor-fold desc="RenderCanvasExt methods">

    @Override
    public void attachTarget(Framebuffer target) {
        ensureOpen();
        if (!(target instanceof GLFramebuffer(int fboId, int width, int height))) {
            throw new IllegalArgumentException("Unsupported frame buffer type: " + target.getClass());
        }
        parent.makeCurrent();
        if (this.fb != null) this.fb.close();
        this.fb = (GLFramebuffer) target;

        glBindFramebuffer(GL_DRAW_FRAMEBUFFER, fboId);
        glViewport(0, 0, width, height);
        glClearColor(1f, 1f, 1f, 0f); // transparent/white by default

        for (Image img : autoLoadImages) uploadImage(img);
    }

    @Override
    public void clear() {
        ensureOpen();
        parent.makeCurrent();
        ensureCurrentBufferBound();
        glClear(GL_COLOR_BUFFER_BIT);
    }

    @Override
    public void flush() {
        ensureOpen();
        parent.makeCurrent();
        ensureCurrentBufferBound();
        glFlush();
    }

    @Override
    public void uploadImage(Image image) {
        ensureOpen();
        parent.makeCurrent();
        ensureCurrentBufferBound();
        if (!textures.containsKey(image)) {
            image.prepare();

            PixelReader reader = image.createPixelReader();
            int width = reader.getWidth();
            int height = reader.getHeight();

            int textureId = glGenTextures();
            textures.put(image, textureId);
            glBindTexture(GL_TEXTURE_2D, textureId);

            ByteBuffer pixels = memAlloc(width * height * Integer.BYTES);
            int[][] data = reader.getAll();
            for (int y = 0; y < height; y++) {
                for (int x = 0; x < width; x++) {
                    int argb = data[y][x];
                    pixels
                            .put(ARGB.red(argb))
                            .put(ARGB.green(argb))
                            .put(ARGB.blue(argb))
                            .put(ARGB.alpha(argb));
                }
            }
            pixels.flip();

            glTexImage2D(
                    GL_TEXTURE_2D,
                    0,
                    GL_RGBA8,
                    width, height,
                    0,
                    GL_RGBA, GL_UNSIGNED_BYTE,
                    pixels
            );
            glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_LINEAR);
            glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_LINEAR);
            glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_S, GL_CLAMP_TO_EDGE);
            glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_T, GL_CLAMP_TO_EDGE);
        }

    }

    // </editor-fold>

    // <editor-fold desc="RenderCanvas methods">

    // Drawing methods

    @Override
    public void drawShape(Shape shape) {
        // Ensure openness and current context
        ensureOpen();
        parent.makeCurrent();
        ensureCurrentBufferBound();

        // Convert Shape to VBO
        FloatList vertices = shapeToVertices(shape);

        if (vertices.isEmpty()) return;
        int vbo = uploadAndBindVertices(vertices);

        // Set up vertex attributes & shader uniforms
        strokeShader.use();
        glEnableVertexAttribArray(0);
        glVertexAttribPointer(0, 2, GL_FLOAT, false, 0, NULL);

        Matrix4f modelViewProj = buildOrthoMatrix().mul(buildTransformMatrix());
        int strokeARGB = currentState.getStrokeARGB();
        float
                a = byteToFloat(ARGB.alpha(strokeARGB)) * byteToFloat(currentState.getAlpha()),
                r = byteToFloat(ARGB.red(strokeARGB)),
                g = byteToFloat(ARGB.green(strokeARGB)),
                b = byteToFloat(ARGB.blue(strokeARGB));

        GraphicEffectMap effects = currentState.getEffects();

        strokeShader
                .setUniform("u_ModelViewProj", modelViewProj)
                .setUniform("u_Color", r, g, b, a)
                .setUniform("u_HueShift", (float) effects.getDouble(GraphicEffect.HUE_SHIFT))
                .setUniform("u_Brightness", (float) effects.getDouble(GraphicEffect.BRIGHTNESS) / 100f)
                .setUniform("u_Opacity", (float) effects.getDouble(GraphicEffect.OPACITY) / 100f);

        // Apply blend function & draw
        glEnable(GL_BLEND);
        applyBlendFunc();

        glLineWidth((float) currentState.getLineWidth());
        glDrawArrays(GL_LINE_STRIP, 0, vertices.size() / 2);

        // Cleanup
        glDisable(GL_BLEND);
        glDisableVertexAttribArray(0);
        glDeleteBuffers(vbo);
        strokeShader.unuse(true);
    }

    @Override
    public void fillShape(Shape shape) {
        ensureOpen();
        parent.makeCurrent();
        ensureCurrentBufferBound();

        // Init common objects
        glEnable(GL_BLEND);
        applyBlendFunc();
        Matrix4f modelViewProj = buildOrthoMatrix().mul(buildTransformMatrix());

        // First fill...
        FloatList fillVertices = shapeToFillVertices(shape);
        if (!fillVertices.isEmpty()) {
            int vbo = uploadAndBindVertices(fillVertices);

            // Set up vertex attributes & shader uniforms
            fillShader.use();
            glEnableVertexAttribArray(0);
            glVertexAttribPointer(0, 2, GL_FLOAT, false, 0, NULL);

            int fillARGB = currentState.getFillARGB();
            float
                    a = byteToFloat(ARGB.alpha(fillARGB)) * byteToFloat(currentState.getAlpha()),
                    r = byteToFloat(ARGB.red(fillARGB)),
                    g = byteToFloat(ARGB.green(fillARGB)),
                    b = byteToFloat(ARGB.blue(fillARGB));

            GraphicEffectMap effects = currentState.getEffects();

            fillShader
                    .setUniform("u_ModelViewProj", modelViewProj)
                    .setUniform("u_Color", r, g, b, a)
                    .setUniform("u_HueShift", (float) effects.getDouble(GraphicEffect.HUE_SHIFT))
                    .setUniform("u_Brightness", (float) effects.getDouble(GraphicEffect.BRIGHTNESS) / 100f)
                    .setUniform("u_Opacity", (float) effects.getDouble(GraphicEffect.OPACITY) / 100f);

            // Draws as triangle fan (assumes convex or simple shape). TODO replace with tessellation
            glDrawArrays(GL_TRIANGLE_FAN, 0, fillVertices.size() / 2);

            // Cleanup
            glDisableVertexAttribArray(0);
            glDeleteBuffers(vbo);
            fillShader.unuse(true);
        }

        // ...then outline
        FloatList outlineVertices = shapeToVertices(shape);
        if (!outlineVertices.isEmpty()) {
            int vbo = uploadAndBindVertices(outlineVertices);

            strokeShader.use();
            glEnableVertexAttribArray(0);
            glVertexAttribPointer(0, 2, GL_FLOAT, false, 0, NULL);

            int strokeARGB = currentState.getStrokeARGB();
            float
                    a = byteToFloat(ARGB.alpha(strokeARGB)) * byteToFloat(currentState.getAlpha()),
                    r = byteToFloat(ARGB.red(strokeARGB)),
                    g = byteToFloat(ARGB.green(strokeARGB)),
                    b = byteToFloat(ARGB.blue(strokeARGB));

            GraphicEffectMap effects = currentState.getEffects();

            strokeShader
                    .setUniform("u_ModelViewProj", modelViewProj)
                    .setUniform("u_Color", r, g, b, a)
                    .setUniform("u_HueShift", (float) effects.getDouble(GraphicEffect.HUE_SHIFT))
                    .setUniform("u_Brightness", (float) effects.getDouble(GraphicEffect.BRIGHTNESS) / 100f)
                    .setUniform("u_Opacity", (float) effects.getDouble(GraphicEffect.OPACITY) / 100f);

            // Draw
            glLineWidth((float) currentState.getLineWidth());
            glDrawArrays(GL_LINE_STRIP, 0, outlineVertices.size() / 2);

            // Cleanup
            glDisableVertexAttribArray(0);
            glDeleteBuffers(vbo);
            strokeShader.unuse(true);
        }

        // Common cleanup
        glDisable(GL_BLEND);
    }

    @Override
    public void drawImage(Image image, double x, double y, double w, double h) {
        ensureOpen();

        // sanity checks
        if (!Double.isFinite(x) || x < 0) {
            throw new IllegalArgumentException("X coordinate must be finite and non-negative, found: " + x);
        }
        if (!Double.isFinite(y) || y < 0) {
            throw new IllegalArgumentException("Y coordinate must be finite and non-negative, found: " + y);
        }
        if (w == ORIGINAL_SIZE || h == ORIGINAL_SIZE) {
            PixelReader reader = image.createPixelReader();
            if (w == ORIGINAL_SIZE) w = reader.getWidth();
            if (h == ORIGINAL_SIZE) h = reader.getHeight();
        }
        if (!Double.isFinite(w) || w <= 0) {
            throw new IllegalArgumentException("Width must be finite and positive, found: " + w);
        }
        if (!Double.isFinite(h) || h <= 0) {
            throw new IllegalArgumentException("Height must be finite and positive, found: " + h);
        }

        parent.makeCurrent();
        ensureCurrentBufferBound();
        glEnable(GL_BLEND);

        if (!textures.containsKey(image)) {
            uploadImage(image);
        }
        int textureId = textures.get(image);

        // === 1. Upload Quad Geometry to GPU ===
        FloatBuffer quadVertices = memAllocFloat(16); // 4 vertices × 4 values (x,y,u,v)
        // Vertex format: x, y, u, v

        quadVertices
                .put((float) x).put((float) y).put(0f).put(0f)             // TL
                .put((float) x).put((float) (y + h)).put(0f).put(1f)       // BL
                .put((float) (x + w)).put((float) (y + h)).put(1f).put(1f) // BR
                .put((float) (x + w)).put((float) y).put(1f).put(0f)       // TR
                .flip();

        int vbo = glGenBuffers();
        glBindBuffer(GL_ARRAY_BUFFER, vbo);
        glBufferData(GL_ARRAY_BUFFER, quadVertices, GL_DYNAMIC_DRAW);

        // === 2. Bind Texture ===
        glActiveTexture(GL_TEXTURE0);
        glBindTexture(GL_TEXTURE_2D, textureId);

        // === 3. Use Image Shader Program ===
        imageShader.use();

        // === 4. Set Up Vertex Attributes ===
        glEnableVertexAttribArray(0); // Position (x,y)
        glEnableVertexAttribArray(1); // TexCoord (u,v)
        glVertexAttribPointer(0, 2, GL_FLOAT, false, 4 * Float.BYTES, 0);
        glVertexAttribPointer(1, 2, GL_FLOAT, false, 4 * Float.BYTES, 2 * Float.BYTES);

        // === 5. Set Uniforms ===
        Matrix4f modelViewProj = buildOrthoMatrix().mul(buildTransformMatrix());
        imageShader
                .setUniform("u_ModelViewProj", modelViewProj)
                .setUniform("u_Texture", 0); // sampler2D bound to unit 0

        // Apply alpha and blend mode
        float alphaMult = byteToFloat(currentState.getAlpha());
        imageShader.setUniform("u_Alpha", alphaMult);
        applyBlendFunc();

        // Pass graphic effects
        GraphicEffectMap effects = currentState.getEffects();
        imageShader
                .setUniform("u_HueShift", (float) effects.getDouble(GraphicEffect.HUE_SHIFT))
                .setUniform("u_Bulge", (float) effects.getDouble(GraphicEffect.BULGE)) // bulge coefficient
                .setUniform("u_Whirl", (float) effects.getDouble(GraphicEffect.WHIRL)) // whirl coefficient: 0 - none, negative - whirl clockwise, positive - counter-clockwise
                .setUniform("u_SkewX", (float) effects.getDouble(GraphicEffect.SKEW_X)) // skew angle: 0 - none, negative - left, positive - right
                .setUniform("u_SkewY", (float) effects.getDouble(GraphicEffect.SKEW_Y)) // skew angle: 0 - none, negative - left, positive - right
                .setUniform("u_Mosaic", (float) effects.getDouble(GraphicEffect.MOSAIC))
                .setUniform("u_Brightness", (float) effects.getDouble(GraphicEffect.BRIGHTNESS) / 100f)
                .setUniform("u_Opacity", (float) effects.getDouble(GraphicEffect.OPACITY) / 100f)
                .setUniform("u_Pixelate", (float) effects.getDouble(GraphicEffect.PIXELATION));

        // === 6. Draw Quad ===
        glDrawArrays(GL_TRIANGLE_FAN, 0, 4);

        // === 7. Cleanup ===
        glDisable(GL_BLEND);
        glDisableVertexAttribArray(0);
        glDisableVertexAttribArray(1);
        glBindBuffer(GL_ARRAY_BUFFER, 0);
        glDeleteBuffers(vbo);
        imageShader.unuse(true);
    }

    @Override
    public RenderCanvas createSubCanvas(double width, double height) {
        Point2D dim = getDimensions();
        if (width > dim.x() || height > dim.y()) {
            throw new IllegalArgumentException("Width and height of a sub-canvas can't be greater than the original");
        }
        GLSubCanvas renderCanvas = new GLSubCanvas(parent, autoLoadImages);
        renderCanvas.attachTarget(new GLFramebuffer((int) width, (int) height));
        renderCanvas.clear();
        return renderCanvas;
    }

    // Current state management

    @Override
    public void translate(double dx, double dy) {
        currentState.translate(dx, dy);
    }

    @Override
    public void rotate(double degrees) {
        currentState.rotate(degrees);
    }

    @Override
    public void scale(double sx, double sy) {
        currentState.scale(sx, sy);
    }

    @Override
    public void setFillARGB(int argb) {
        currentState.setFillARGB(argb);
    }

    @Override
    public void setStrokeARGB(int argb) {
        currentState.setStrokeARGB(argb);
    }

    @Override
    public void setLineWidth(double width) {
        currentState.setLineWidth(width);
    }

    @Override
    public void setAlpha(byte alpha) {
        currentState.setAlpha(alpha);
    }

    @Override
    public void setBlendMode(BlendMode mode) {
        currentState.setBlendMode(mode);
    }

    @Override
    public void setEffects(GraphicEffectMap effects) {
        currentState.setEffects(effects);
    }

    @Override
    public void clip(Shape shape) {
        currentState.setClip(shape);
    }

    @Override
    public void resetClip() {
        currentState.setClip(null);
    }

    @Override
    public void save() {
        stateStack.push(currentState.copy());
    }

    @Override
    public void restore() {
        if (!stateStack.isEmpty()) {
            currentState = stateStack.pop();
        }
    }

    private static final GraphicEffectMap EMPTY = new GraphicEffectMap();

    @Override
    public void setIdentity() {
        currentState.setTranslateX(0);
        currentState.setTranslateY(0);
        currentState.setRotationDegrees(0);
        currentState.setScaleX(1);
        currentState.setScaleY(1);
        currentState.setFillARGB(0xFF_00_00_00);
        currentState.setStrokeARGB(0xFF_00_00_00);
        currentState.setLineWidth(1);
        currentState.setAlpha((byte) 255);
        currentState.setBlendMode(BlendMode.ADD);
        currentState.setEffects(EMPTY);
        currentState.setClip(null);
    }

    // Other

    @Override
    public Point2D getDimensions() {
        ensureOpen();
        if (fb == null) {
            throw new IllegalStateException("No buffer attached");
        }
        return fb.getDimensions();
    }

    @Override
    public OpenGLContext getContext() {
        return parent;
    }

    @Override
    public void close() {
        if (!closed) {
            textures.values().forEach(GL46::glDeleteTextures);
            textures.clear();
            strokeShader.close();
            fillShader.close();
            if (fb != null) {
                fb.close();
                fb = null;
            }
            closed = true;
        }
    }

    // </editor-fold>

    // Private implementation

    private void applyBlendFunc() {
        switch (currentState.getBlendMode()) {
            case ADD -> {
                // sum all components
                glBlendFunc(GL_ONE, GL_ONE);
                glBlendEquation(GL_FUNC_ADD);
            }
            case BLEND_SUBTRACT -> {
                // Subtract all components
                glBlendFunc(GL_ONE, GL_ONE);
                glBlendEquation(GL_FUNC_REVERSE_SUBTRACT); // reversed addition - subtraction
            }
            case RGB_SUBTRACT -> {
                // Subtract RGB components, sum alpha components
                glBlendFunc(GL_ONE, GL_ONE);
                glBlendEquationSeparate(GL_FUNC_REVERSE_SUBTRACT, GL_FUNC_ADD); // reverse only RGB components
            }
            case BLEND_MULTIPLY -> {
                // multiply all components
                glBlendFunc(GL_DST_COLOR, GL_ZERO);
                glBlendEquation(GL_FUNC_ADD);
            }
            case RGB_MULTIPLY -> {
                // multiply RGB components, sum alpha components
                glBlendFuncSeparate(GL_DST_COLOR, GL_ZERO, GL_ONE, GL_ONE);
                glBlendEquation(GL_FUNC_ADD);
            }
        }
    }

    private FloatList shapeToVertices(Shape shape) {
        Area area = shape instanceof Area a ? a : new Area(shape);
        PathIterator itr = area.getPathIterator(null);
        double[] coords = new double[6];
        FloatList vertices = new FloatArrayList();

        double startX = 0, startY = 0;
        boolean isMoveTo = true;

        while (!itr.isDone()) {
            int type = itr.currentSegment(coords);
            switch (type) {
                case PathIterator.SEG_MOVETO:
                    if (!isMoveTo) {
                        // Close previous subpath by connecting to start point
                        vertices.add((float) startX);
                        vertices.add((float) startY);
                    }
                    startX = coords[0];
                    startY = coords[1];
                    isMoveTo = false;
                    break;

                case PathIterator.SEG_LINETO:
                    if (isMoveTo) break; // Skip degenerate segments
                    vertices.add((float) coords[0]);
                    vertices.add((float) coords[1]);
                    break;

                case PathIterator.SEG_CLOSE:
                    if (!isMoveTo) {
                        vertices.add((float) startX);
                        vertices.add((float) startY);
                    }
                    isMoveTo = true; // Triggers new MOVETO on next SEG_MOVETO
                    break;
            }
            itr.next();
        }

        return vertices;
    }

    /**
     * Like {@link #shapeToVertices(Shape)}, but, at the end, closes the path if unclosed. This ensures
     * a closed fill area.
     */
    private FloatList shapeToFillVertices(Shape shape) {
        Area area = shape instanceof Area a ? a : new Area(shape);
        PathIterator itr = area.getPathIterator(null, 0.2); // Flatness controls curve accuracy
        double[] coords = new double[6];
        FloatList vertices = new FloatArrayList();

        double startX = 0, startY = 0;
        boolean isMoveTo = true;

        while (!itr.isDone()) {
            int type = itr.currentSegment(coords);
            switch (type) {
                case PathIterator.SEG_MOVETO:
                    if (!isMoveTo) {
                        // Close previous contour
                        vertices.add((float) startX);
                        vertices.add((float) startY);
                    }
                    startX = coords[0];
                    startY = coords[1];
                    isMoveTo = false;
                    break;

                case PathIterator.SEG_LINETO:
                    if (isMoveTo) break;
                    vertices.add((float) coords[0]);
                    vertices.add((float) coords[1]);
                    break;

                case PathIterator.SEG_CLOSE:
                    if (!isMoveTo) {
                        vertices.add((float) startX);
                        vertices.add((float) startY);
                    }
                    isMoveTo = true;
                    break;
            }
            itr.next();
        }

        // Close final contour if open
        if (!isMoveTo) {
            vertices.add((float) startX);
            vertices.add((float) startY);
        }

        return vertices;
    }

    private int uploadAndBindVertices(FloatCollection vertices) {
        FloatBuffer vertexData = memAllocFloat(vertices.size());
        vertices.forEach(vertexData::put);
        vertexData.flip();

        int vbo = glGenBuffers();
        glBindBuffer(GL_ARRAY_BUFFER, vbo);
        glBufferData(GL_ARRAY_BUFFER, vertexData, GL_DYNAMIC_DRAW);

        return vbo;
    }

    private Matrix4f buildOrthoMatrix() {
        int w = fb.width(), h = fb.height();
        return new Matrix4f().setOrtho(0, w, h, 0, -1, 1); // Y-down to match Java2D
    }

    protected void ensureCurrentBufferBound() {
        glBindFramebuffer(GL_FRAMEBUFFER, fb.fboId());
    }

    // Helper: Build transform from GraphicsState
    private Matrix4f buildTransformMatrix() {
        Matrix4f translate = new Matrix4f().translation((float) currentState.getTranslateX(), (float) currentState.getTranslateY(), 0);
        Matrix4f rotate = new Matrix4f().rotationZ((float) Math.toRadians(-currentState.getRotationDegrees())); // Clockwise → negative angle
        Matrix4f scale = new Matrix4f().scaling((float) currentState.getScaleX(), (float) currentState.getScaleY(), 1);
        return new Matrix4f().mul(translate).mul(rotate).mul(scale);
    }

    /**
     * Converts a color component from unsigned byte (0 - 255) to float (0.0 - 1.0).
     *
     * @param b the color component
     */
    private static float byteToFloat(byte b) {
        return Byte.toUnsignedInt(b) / 255f;
    }

    protected void ensureOpen() {
        if (closed) {
            throw new IllegalStateException("This canvas is closed");
        }
    }
}

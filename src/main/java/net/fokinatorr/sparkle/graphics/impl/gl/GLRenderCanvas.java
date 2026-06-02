package net.fokinatorr.sparkle.graphics.impl.gl;

import lombok.experimental.FieldDefaults;
import org.joml.Matrix4f;
import net.fokinatorr.sparkle.effect.graphics.GraphicEffect;
import net.fokinatorr.sparkle.effect.graphics.GraphicEffectMap;
import net.fokinatorr.sparkle.graphics.ARGB;
import net.fokinatorr.sparkle.graphics.BlendMode;
import net.fokinatorr.sparkle.graphics.image.Image;
import net.fokinatorr.sparkle.graphics.image.RasterImage;
import net.fokinatorr.sparkle.graphics.image.VectorImage;
import net.fokinatorr.sparkle.graphics.impl.GraphicsState;
import net.fokinatorr.sparkle.graphics.impl.RenderCanvasExt;
import net.fokinatorr.sparkle.graphics.impl.gl.element.GLTransformedVertexArray;
import net.fokinatorr.sparkle.graphics.impl.gl.shader.GLShaderProgram;
import net.fokinatorr.sparkle.graphics.impl.gl.shader.GLShaderProgramCache;
import net.fokinatorr.sparkle.graphics.impl.gl.shader.ShaderType;
import net.fokinatorr.sparkle.graphics.render.framebuffer.Framebuffer;

import java.awt.*;
import java.awt.geom.AffineTransform;
import java.util.*;

import static lombok.AccessLevel.PROTECTED;
import static org.lwjgl.opengl.GL46.*;
import static net.fokinatorr.sparkle.graphics.impl.gl.shader.ShaderLoader.loadShader;

import net.fokinatorr.sparkle.phys2d.Point2D;
import net.fokinatorr.sparkle.util.Mth;

/**
 * An OpenGL render canvas that accepts {@link GLFramebuffer}s.
 */
@FieldDefaults(level = PROTECTED)
public class GLRenderCanvas implements RenderCanvasExt {

    private static final GraphicEffectMap EMPTY = new GraphicEffectMap();
    private static final Matrix4f IDENTITY_MATRIX = new Matrix4f();

    final OpenGLContext parent;

    final Deque<GraphicsState> stateStack = new LinkedList<>();
    GraphicsState currentState = new GraphicsState();

    final GLShaderProgram strokeShader;
    final GLShaderProgram fillShader;
    final GLShaderProgram imageShader;

    final Matrix4f viewProjection = new Matrix4f();
    GLFramebuffer fb;

    final boolean clearWhite;
    boolean closed;


    public GLRenderCanvas(OpenGLContext parent, boolean clearWhite) {
        this.parent = parent;
        this.clearWhite = clearWhite;

        parent.makeCurrent();
        GLShaderProgramCache programCache = parent.getProgramCache();
        // Compile shaders with error checking
        strokeShader = programCache.getOrCreate("stroke", () -> GLShaderProgram.compile(Map.of(
                ShaderType.VERTEX, loadShader("stroke.vert.glsl"),
//                ShaderType.GEOMETRY, loadShader("stroke.geom.glsl"),
                ShaderType.FRAGMENT, loadShader("stroke.frag.glsl")
        )));
        checkError();

        fillShader = programCache.getOrCreate("fill", () -> GLShaderProgram.compile(Map.of(
                ShaderType.VERTEX, loadShader("fill.vert.glsl"),
                ShaderType.FRAGMENT, loadShader("fill.frag.glsl")
        )));
        checkError();

        imageShader = programCache.getOrCreate("image", () -> GLShaderProgram.compile(Map.of(
                ShaderType.VERTEX, loadShader("image.vert.glsl"),
                ShaderType.FRAGMENT, loadShader("image.frag.glsl")
        )));
        checkError();
    }

    // <editor-fold desc="RenderCanvasExt methods">

    @Override
    public void attachTarget(Framebuffer target) {
        ensureOpen();
        if (!(target instanceof GLFramebuffer(int fboId, int _, int width, int height))) {
            throw new IllegalArgumentException("Unsupported frame buffer type: " + target.getClass());
        }
        parent.makeCurrent();
        checkError();
        if (this.fb != null) this.fb.close();
        this.fb = (GLFramebuffer) target;

        glBindFramebuffer(GL_DRAW_FRAMEBUFFER, fboId);
        checkError();
        glViewport(0, 0, width, height);
        checkError();
        viewProjection.setOrtho2D(0, fb.width(), fb.height(), 0);
        if (clearWhite) {
            glClearColor(1f, 1f, 1f, 1f);
        } else {
            glClearColor(0f, 0f, 0f, 0f);
        }
        checkError();
    }

    @Override
    public void clear() {
        ensureOpen();
        parent.makeCurrent();
        currentState.getTransformStack().clear();
        ensureDrawBufferBound();
        glClear(GL_COLOR_BUFFER_BIT);
        checkError();
    }

    @Override
    public void flush() {
        ensureOpen();
        parent.makeCurrent();
        ensureDrawBufferBound();
        glFlush();
        checkError();
    }
    // </editor-fold>

    // <editor-fold desc="RenderCanvas methods">

    // Drawing methods

    /**
     * Setup before outline operation(s)
     * @return valid line width range
     */
    private float[] outlineSetup() {
        // Ensure that we're open and parent context is current
        ensureOpen();
        parent.makeCurrent();
        ensureDrawBufferBound();

        float[] lineWidthRange = {1, 1};
        glGetFloatv(GL_SMOOTH_LINE_WIDTH_RANGE, lineWidthRange);
        strokeShader.use();
        checkError();
        applyBlendFunc();
        applyClip();

        return lineWidthRange;
    }

    /**
     * {@link #outlineSetup()} must be called before calling this method
     */
    private void doOutline(GLTransformedVertexArray outlineVAO, float[] lineWidthRange) {
        outlineVAO.bind();
        buildTransformMatrix(outlineVAO.getTransform());
        outlineVAO.setDirtyTransform();

        // Set up vertex attributes & shader uniforms
        int strokeARGB = currentState.getStrokeARGB();
        float
                a = byteToFloat(ARGB.alpha(strokeARGB)) * byteToFloat(currentState.getAlpha()),
                r = byteToFloat(ARGB.red(strokeARGB)),
                g = byteToFloat(ARGB.green(strokeARGB)),
                b = byteToFloat(ARGB.blue(strokeARGB));

        GraphicEffectMap effects = currentState.getEffects();

        strokeShader
                .setUniform("u_Proj", viewProjection)
                .setUniform("u_Model", outlineVAO.getTotalTransform())
                .setUniform("u_Color", r, g, b, a)
                .setUniform("u_HueShift", (float) effects.getDouble(GraphicEffect.HUE_SHIFT))
                .setUniform("u_Brightness", (float) effects.getDouble(GraphicEffect.BRIGHTNESS) / 100f)
                .setUniform("u_Opacity", 1 - (float) effects.getDouble(GraphicEffect.FADE) / 100f);
        checkError();

        // Draw
        glLineWidth((float) Mth.clamp(currentState.getLineWidth(), lineWidthRange[0], lineWidthRange[1]));
        checkError();
        glDrawArrays(GL_LINE_STRIP, 0, outlineVAO.getVertexArray().getVertexCount());
        checkError();
    }

    /**
     * Cleanup after outline operation(s)
     */
    private void outlineTeardown() {
        GLTransformedVertexArray.unbind();
        strokeShader.unuse(true);
        checkError();
    }

    @Override
    public void drawShape(Shape shape) {
        float[] lineWidthRange = outlineSetup();

        for (GLTransformedVertexArray outlineVAO : parent.getVaoCache().outline(shape)) {
            doOutline(outlineVAO, lineWidthRange);
        }

        outlineTeardown();
    }

    @Override
    public void drawRect(double x, double y, double w, double h) {
        float[] lineWidthRange = outlineSetup();
        doOutline(parent.getVaoCache().rect((float) x, (float) y, (float) w, (float) h), lineWidthRange);
        outlineTeardown();
    }

    @Override
    public void drawOval(double x, double y, double w, double h) {
        float[] lineWidthRange = outlineSetup();
        doOutline(parent.getVaoCache().oval((float) x, (float) y, (float) w, (float) h), lineWidthRange);
        outlineTeardown();
    }

    @Override
    public void drawLine(double x1, double y1, double x2, double y2) {
        float[] lineWidthRange = outlineSetup();
        doOutline(parent.getVaoCache().line((float) x1, (float) y1, (float) x2, (float) y2), lineWidthRange);
        outlineTeardown();
    }

    // Filling methods

    /**
     * Setup before fill operation(s)
     */
    private void fillSetup() {
        // Ensure we're open and parent context is current
        ensureOpen();
        parent.makeCurrent();
        checkError();
        ensureDrawBufferBound();

        fillShader.use();
        checkError();
        applyBlendFunc();
        applyClip();
    }

    /**
     * {@link #fillSetup()} must be called before calling this method
     */
    private void doFill(GLTransformedVertexArray fillVAO, boolean triangleFan) {
        fillVAO.bind();
        buildTransformMatrix(fillVAO.getTransform());
        fillVAO.setDirtyTransform();

        int fillARGB = currentState.getFillARGB();
        float
                a = byteToFloat(ARGB.alpha(fillARGB)) * byteToFloat(currentState.getAlpha()),
                r = byteToFloat(ARGB.red(fillARGB)),
                g = byteToFloat(ARGB.green(fillARGB)),
                b = byteToFloat(ARGB.blue(fillARGB));

        GraphicEffectMap effects = currentState.getEffects();

        fillShader
                .setUniform("u_Proj", viewProjection)
                .setUniform("u_Model", fillVAO.getTotalTransform())
                .setUniform("u_Color", r, g, b, a)
                .setUniform("u_HueShift", (float) effects.getDouble(GraphicEffect.HUE_SHIFT))
                .setUniform("u_Brightness", (float) effects.getDouble(GraphicEffect.BRIGHTNESS) / 100f)
                .setUniform("u_Opacity", 1 - (float) effects.getDouble(GraphicEffect.FADE) / 100f);
        checkError();

        if (triangleFan) {
            glDrawArrays(GL_TRIANGLE_FAN, 0, fillVAO.getVertexArray().getVertexCount());
        } else {
            glDrawElements(GL_TRIANGLES, fillVAO.getVertexArray().getIndexCount(), GL_UNSIGNED_INT, 0);
        }
        checkError();
    }

    /**
     * Cleanup after outline operation(s)
     */
    private void fillTeardown() {
        GLTransformedVertexArray.unbind();
        fillShader.unuse(true);
        checkError();
    }

    @Override
    public void fillShape(Shape shape) {
        // First fill...
        fillSetup();
        for (GLTransformedVertexArray fillVAO : parent.getVaoCache().triangulate(shape)) {
            doFill(fillVAO, false);
        }
        fillTeardown();

        // ...then outline

        float[] lineWidthRange = outlineSetup();
        for (GLTransformedVertexArray outlineVAO : parent.getVaoCache().outline(shape)) {
            doOutline(outlineVAO, lineWidthRange);
        }
        outlineTeardown();
    }

    @Override
    public void fillRect(double x, double y, double w, double h) {
        fillSetup();
        GLTransformedVertexArray rect = parent.getVaoCache().rect((float) x, (float) y, (float) w, (float) h);
        doFill(rect, false);
        fillTeardown();
        float[] lineWidthRange = outlineSetup();
        doOutline(rect, lineWidthRange);
        outlineTeardown();
    }

    @Override
    public void fillOval(double x, double y, double w, double h) {
        fillSetup();
        GLTransformedVertexArray oval = parent.getVaoCache().oval((float) x, (float) y, (float) w, (float) h);
        doFill(oval, true);
        fillTeardown();
        float[] lineWidthRange = outlineSetup();
        doOutline(oval, lineWidthRange);
        outlineTeardown();
    }

    // Image drawing

    @Override
    public void drawImage(Image image, double x, double y, double w, double h) {
        ensureOpen();

        // sanity checks
        if (!Double.isFinite(x)) {
            throw new IllegalArgumentException("X coordinate must be finite, found: " + x);
        }
        if (!Double.isFinite(y)) {
            throw new IllegalArgumentException("Y coordinate must be finite, found: " + y);
        }
        if (w == ORIGINAL_SIZE || h == ORIGINAL_SIZE) {
            if (!image.isReady()) image.prepare();
            if (w == ORIGINAL_SIZE) w = image.getIntrinsicWidth();
            if (h == ORIGINAL_SIZE) h = image.getIntrinsicHeight();
        }
        if (!Double.isFinite(w) || w <= 0) {
            throw new IllegalArgumentException("Width must be finite and positive, found: " + w);
        }
        if (!Double.isFinite(h) || h <= 0) {
            throw new IllegalArgumentException("Height must be finite and positive, found: " + h);
        }

        if (image instanceof RasterImage raster) {
            drawUploadedImage(parent.getTextureCache().getOrUploadRaster(raster), x, y, w, h);
        } else if (image instanceof VectorImage vector) {
            drawUploadedImage(parent.getTextureCache().getOrUploadVector(vector, new Point2D(w, h)), x, y, w, h);
        }
    }

    /**
     * Draws a texture that's already uploaded to GPU memory.
     * @param textureId the GL texture name
     */
    void drawUploadedImage(int textureId, double x, double y, double w, double h) {
        parent.makeCurrent();
        checkError();
        ensureDrawBufferBound();

        GLTransformedVertexArray imageVAO = parent.getVaoCache().rectImg((float) x, (float) y, (float) w, (float) h);
        imageVAO.bind();
        checkError();
        buildTransformMatrix(imageVAO.getTransform());
        imageVAO.setDirtyTransform();

        // === 1. Bind Texture ===
        glActiveTexture(GL_TEXTURE0);
        checkError();
        glBindTexture(GL_TEXTURE_2D, textureId);
        checkError();

        // === 2. Use Image Shader Program ===
        imageShader.use();
        checkError();

        // === 3. Set Uniforms ===
        imageShader
                .setUniform("u_Proj", viewProjection)
                .setUniform("u_Model", imageVAO.getTotalTransform())
                .setUniform("u_Texture", 0) // sampler2D 0 <-> GL_TEXTURE0, current active texture unit
                .setUniform("u_Alpha", byteToFloat(currentState.getAlpha()));
        checkError();

        // Apply blend mode and clip
        applyBlendFunc();
        applyClip();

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
                .setUniform("u_Opacity", 1 - (float) effects.getDouble(GraphicEffect.FADE) / 100f)
                .setUniform("u_Pixelation", (float) effects.getDouble(GraphicEffect.PIXELATION));
        checkError();

        // === 4. Draw Quad ===
        glDrawElements(GL_TRIANGLES, imageVAO.getVertexArray().getIndexCount(), GL_UNSIGNED_INT, 0);
        checkError();

        // === 5. Cleanup ===
        GLTransformedVertexArray.unbind();
        imageShader.unuse(true);
        checkError();
    }

    @Override
    public GLSubCanvas createSubCanvas(double width, double height) {
        ensureOpen();
        parent.makeCurrent();
        checkError();

        Point2D dim = getDimensions();
        if (width > dim.x() || height > dim.y()) {
            throw new IllegalArgumentException("Width and height of a sub-canvas can't be greater than the original");
        }
        if (width <= 0 || height <= 0) {
            throw new IllegalArgumentException("Width and height of a sub-canvas most be positive");
        }
        GLSubCanvas renderCanvas = new GLSubCanvas(this);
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
    public void mulTransform(AffineTransform at) {
        currentState.mulTransform(at);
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
    public void clip(double x, double y, double w, double h) {
        if (!Double.isFinite(x)) {
            throw new IllegalArgumentException("X coordinate must be finite, found: " + x);
        }
        if (!Double.isFinite(y)) {
            throw new IllegalArgumentException("Y coordinate must be finite, found: " + y);
        }
        if (!Double.isFinite(w) || w <= 0) {
            throw new IllegalArgumentException("Width must be finite and positive, found: " + w);
        }
        if (!Double.isFinite(h) || h <= 0) {
            throw new IllegalArgumentException("Height must be finite and positive, found: " + h);
        }
        currentState.setClipX(x);
        currentState.setClipY(y);
        currentState.setClipW(w);
        currentState.setClipH(h);
    }

    @Override
    public void resetClip() {
        currentState.resetClip();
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

    @Override
    public void setIdentity() {
        currentState.getTransformStack().clear();
        currentState.setFillARGB(0xFF_00_00_00);
        currentState.setStrokeARGB(0xFF_00_00_00);
        currentState.setLineWidth(1);
        currentState.setAlpha((byte) 255);
        currentState.setBlendMode(BlendMode.NORMAL);
        currentState.setEffects(EMPTY);
        currentState.resetClip();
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
            case NORMAL -> {
                // Standard alpha compositing
                glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);
                glBlendEquation(GL_FUNC_ADD);
            }
            case ADD -> {
                // Sum all components
                glBlendFunc(GL_ONE, GL_ONE);
                glBlendEquation(GL_FUNC_ADD);
            }
            case BLEND_SUBTRACT -> {
                // Subtract all components
                glBlendFunc(GL_ONE, GL_ONE);
                glBlendEquation(GL_FUNC_SUBTRACT);
            }
            case RGB_SUBTRACT -> {
                // Subtract RGB components, sum alpha components
                glBlendFunc(GL_ONE, GL_ONE);
                glBlendEquationSeparate(GL_FUNC_SUBTRACT, GL_FUNC_ADD);
            }
            case BLEND_MULTIPLY -> {
                // Multiply all components
                glBlendFunc(GL_DST_COLOR, GL_ZERO);
                glBlendEquation(GL_FUNC_ADD);
            }
            case RGB_MULTIPLY -> {
                // Multiply RGB components, sum alpha components
                glBlendFuncSeparate(GL_DST_COLOR, GL_ZERO, GL_ONE, GL_ONE);
                glBlendEquation(GL_FUNC_ADD);
            }
        }
        checkError();
    }

    private void applyClip() {
        if (currentState.hasClip()) {
            glScissor(
                    (int) currentState.getClipX(),
                    (int) currentState.getClipY(),
                    (int) currentState.getClipW(),
                    (int) currentState.getClipH()
            );
            checkError();
        }
    }

    private void ensureDrawBufferBound() {
        ensureBufferBound(true);
    }

    protected void ensureBufferBound(boolean draw) {
        if (fb == null) {
            throw new IllegalStateException("No framebuffer attached");
        }
        glBindFramebuffer(draw ? GL_DRAW_FRAMEBUFFER : GL_READ_FRAMEBUFFER, fb.fboId());
        checkError();
        glViewport(0, 0, fb.width(), fb.height());
        checkError();
    }

    protected static void checkError() {
        int error = glGetError();
        if (error != GL_NO_ERROR) {
            throw new RuntimeException("OpenGL error: 0x" + Integer.toHexString(error).toUpperCase());
        }
    }

    private Matrix4f buildTransformMatrix() {
        if (!currentState.hasTransform()) return IDENTITY_MATRIX;
        Matrix4f mat = new Matrix4f();
        buildTransformMatrix(mat);
        return mat;
    }

    private void buildTransformMatrix(Matrix4f dest) {
        dest.identity();
        if (currentState.hasTransform()) {
            // Deque.push prepends elements, so we just iterate normally to get reverse transform order
            currentState.getTransformStack().forEach(op -> op.apply(dest));
        }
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

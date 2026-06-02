package net.fokinatorr.sparkle.graphics.impl.sw;

import lombok.experimental.UtilityClass;
import net.fokinatorr.sparkle.graphics.ARGB;
import net.fokinatorr.sparkle.graphics.PixelReader;
import net.fokinatorr.sparkle.graphics.PixelWriter;
import net.fokinatorr.sparkle.util.Mth;

import java.util.Objects;

/**
 * High-quality image scaling using bicubic interpolation.
 * <p>
 * Based on Catmull-Rom kernel: sharp, no oversharpening.
 */
@UtilityClass
public final class Scaling {

    /**
     * Resizes an image using bicubic interpolation.
     *
     * @param src the source pixel data
     * @param dst the destination pixel data
     */
    public void bicubicResize(PixelReader src, PixelWriter dst) {
        Objects.requireNonNull(src, "source");
        Objects.requireNonNull(dst, "destination");

        int
                srcWidth = src.getWidth(), srcHeight = src.getHeight(),
                targetWidth = dst.getWidth(), targetHeight = dst.getHeight();

        double xRatio = (double) srcWidth / targetWidth;
        double yRatio = (double) srcHeight / targetHeight;

        for (int ty = 0; ty < targetHeight; ty++) {
            double sy = ty * yRatio;
            int y = (int) Math.floor(sy);
            double dy = sy - y;

            for (int tx = 0; tx < targetWidth; tx++) {
                double sx = tx * xRatio;
                int x = (int) Math.floor(sx);
                double dx = sx - x;

                dst.setARGB(tx, ty, bicubicSample(src, srcWidth, srcHeight, x, y, dx, dy));
            }
        }
    }

    /**
     * Samples one pixel using bicubic interpolation.
     */
    private int bicubicSample(
            PixelReader src,
            int w,
            int h,
            int x,
            int y,
            double dx,
            double dy
    ) {
        double[] coeffsY = cubicCoeffs(dy);
        double[] coeffsX = cubicCoeffs(dx);

        double r = 0, g = 0, b = 0, a = 0;

        for (int j = -1; j <= 2; j++) {
            double wy = coeffsY[j + 1];
            int yj = y + j;

            for (int i = -1; i <= 2; i++) {
                double wx = coeffsX[i + 1];
                int xi = x + i;

                int argb = getPixelSafe(src, w, h, xi, yj);
                double wgt = wx * wy;

                r += (argb & 0xFF) * wgt;
                g += ((argb >> 8) & 0xFF) * wgt;
                b += ((argb >> 16) & 0xFF) * wgt;
                a += ((argb >> 24) & 0xFF) * wgt;
            }
        }

        return ARGB.color(
            (byte) clamp(a),
            (byte) clamp(r),
            (byte) clamp(g),
            (byte) clamp(b)
        );
    }

    /**
     * Catmull-Rom cubic kernel: B=0, C=0.5
     */
    private double[] cubicCoeffs(double x) {
        double x2 = x * x;
        double x3 = x2 * x;

        return new double[] {
            -0.5 * x3 + x2 - 0.5 * x,
             1.5 * x3 - 2.5 * x2 + 1.0,
            -1.5 * x3 + 2.0 * x2 + 0.5 * x,
             0.5 * x3 - 0.5 * x2
        };
    }

    /**
     * Gets pixel with edge clamping.
     */
    private int getPixelSafe(PixelReader src, int w, int h, int x, int y) {
        x = Mth.clamp(x, 0, w - 1);
        y = Mth.clamp(y, 0, h - 1);
        return src.getARGB(x, y);
    }

    private static int clamp(double v) {
        return Mth.clamp(Math.round(v), 0, 255);
    }
}
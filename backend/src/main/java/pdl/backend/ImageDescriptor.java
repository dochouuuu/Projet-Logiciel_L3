package pdl.backend;

import java.awt.image.BufferedImage;
import boofcv.struct.image.GrayU8;
import boofcv.struct.image.GrayS16;
import boofcv.alg.color.ColorHsv;
import boofcv.io.image.ConvertBufferedImage;
import boofcv.io.image.UtilImageIO;
import boofcv.struct.image.GrayU8;
import boofcv.struct.image.ImageType;
import boofcv.struct.image.Planar;
import boofcv.io.image.UtilImageIO;
import boofcv.struct.image.GrayU8;
import java.awt.Color;

public class ImageDescriptor {

    public static void convolution(GrayU8 input, GrayS16 output, int[][] kernel) {

        int width = kernel[0].length / 2;
        int height = kernel.length / 2;

        for (int y = 0; y < input.height; y++) {
            for (int x = 0; x < input.width; x++) {

                int sum = 0;

                for (int dy = -height; dy <= height; dy++) {
                    for (int dx = -width; dx <= width; dx++) {

                        int xi = x + dx;
                        int yj = y + dy;

                        if (xi >= 0 && xi < input.width && yj >= 0 && yj < input.height) {
                            int pixel = input.get(xi, yj);
                            int k = kernel[dy + height][dx + width];
                            sum += pixel * k;
                        }
                    }
                }

                output.set(x, y, sum);
            }
        }
    }

    // Histogram 1D
    public static int[] gradientHistogram(GrayU8 input, int nBins) {

        int[][] kernelX = { { -1, 0, 1 }, { -2, 0, 2 }, { -1, 0, 1 } };
        int[][] kernelY = { { -1, -2, -1 }, { 0, 0, 0 }, { 1, 2, 1 } };

        GrayS16 gradX = new GrayS16(input.width, input.height);
        GrayS16 gradY = new GrayS16(input.width, input.height);

        convolution(input, gradX, kernelX);
        convolution(input, gradY, kernelY);

        int[] hist = new int[nBins];

        for (int y = 0; y < input.height; y++) {
            for (int x = 0; x < input.width; x++) {

                int gx = gradX.get(x, y);
                int gy = gradY.get(x, y);

                double angle = Math.atan2(gy, gx);
                angle = Math.toDegrees(angle);

                if (angle < 0)
                    angle += 180;

                int bin = (int) (angle / 180.0 * nBins);
                if (bin >= nBins)
                    bin = nBins - 1;

                hist[bin]++;
            }
        }

        return hist;
    }

    // Histogram 2D

    public static int[][] hueSaturationHistogram(BufferedImage image, int nHueBins, int nSatBins) {
        int[][] hist = new int[nHueBins][nSatBins];

        int width = image.getWidth();
        int height = image.getHeight();

        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                Color color = new Color(image.getRGB(x, y));
                float[] hsv = Color.RGBtoHSB(color.getRed(), color.getGreen(), color.getBlue(), null);

                int hBin = Math.min((int) (hsv[0] * nHueBins), nHueBins - 1);
                int sBin = Math.min((int) (hsv[1] * nSatBins), nSatBins - 1);

                hist[hBin][sBin]++;
            }
        }

        return hist;
    }

    // Histogram 3D
    public static int[][][] rgbHistogram(BufferedImage image, int bins) {

        int[][][] histogram = new int[bins][bins][bins];

        for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth(); x++) {

                Color color = new Color(image.getRGB(x, y));

                int r = color.getRed();
                int g = color.getGreen();
                int b = color.getBlue();

                int rBin = r * bins / 256;
                int gBin = g * bins / 256;
                int bBin = b * bins / 256;

                histogram[rBin][gBin][bBin]++;
            }
        }

        return histogram;
    }

    public static int[] flatten2D(int[][] tab) {
        int rows = tab.length;
        int cols = tab[0].length;

        int[] res = new int[rows * cols];
        int index = 0;

        for (int i = 0; i < rows; i++) {
            for (int j = 0; j < cols; j++) {
                res[index++] = tab[i][j];
            }
        }

        return res;
    }

    public static int[] flatten3D(int[][][] tab) {

        int x = tab.length;
        int y = tab[0].length;
        int z = tab[0][0].length;

        int[] res = new int[x * y * z];
        int index = 0;

        for (int i = 0; i < x; i++) {
            for (int j = 0; j < y; j++) {
                for (int k = 0; k < z; k++) {
                    res[index++] = tab[i][j][k];
                }
            }
        }

        return res;
    }

    public static int[][] unflatten2D(int[] tab, int rows, int cols) {
        int[][] res = new int[rows][cols];
        for (int i = 0; i < rows; i++) {
            for (int j = 0; j < cols; j++) {
                res[i][j] = tab[i * cols + j];
            }
        }
        return res;
    }

    public static int[][][] unflatten3D(int[] tab, int dim1, int dim2, int dim3) {
        int[][][] res = new int[dim1][dim2][dim3];
        int index = 0;
        for (int i = 0; i < dim1; i++) {
            for (int j = 0; j < dim2; j++) {
                for (int k = 0; k < dim3; k++) {
                    res[i][j][k] = tab[index++];
                }
            }
        }
        return res;
    }

    public static double distance(int[] h1, int[] h2) {
        double sum = 0;
        for (int i = 0; i < h1.length; i++) {
            double diff = h1[i] - h2[i];
            sum += diff * diff;
        }
        return Math.sqrt(sum);
    }

    public static double distance2D(int[][] h1, int[][] h2) {
        double sum = 0;
        for (int i = 0; i < h1.length; i++) {
            for (int j = 0; j < h1[i].length; j++) {
                double diff = h1[i][j] - h2[i][j];
                sum += diff * diff;
            }
        }
        return Math.sqrt(sum);
    }

    public static double distance3D(int[][][] h1, int[][][] h2) {
        double sum = 0;
        for (int i = 0; i < h1.length; i++) {
            for (int j = 0; j < h1[i].length; j++) {
                for (int k = 0; k < h1[i][j].length; k++) {
                    double diff = h1[i][j][k] - h2[i][j][k];
                    sum += diff * diff;
                }
            }
        }
        return Math.sqrt(sum);
    }

    public static float[] normalize1D(int[] hist) {
        float sum = 0;
        for (int v : hist)
            sum += v;

        float[] res = new float[hist.length];
        if (sum == 0)
            return res;

        for (int i = 0; i < hist.length; i++) {
            res[i] = hist[i] / sum;
        }
        return res;
    }

    public static float[] normalizeFlat(int[] hist) {
        float sum = 0;
        for (int v : hist)
            sum += v;

        float[] res = new float[hist.length];
        if (sum == 0)
            return res;

        for (int i = 0; i < hist.length; i++) {
            res[i] = hist[i] / sum;
        }
        return res;
    }

}
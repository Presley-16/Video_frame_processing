package com.capstone.utils;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;

import javax.imageio.ImageIO;

public class ImageProcessing {
    public static File applyGrayscale(File inputFile) {
        try {
            // Read the input image
            BufferedImage colorImage = ImageIO.read(inputFile);
            if (colorImage == null) {
                throw new IOException("Failed to read input image: " + inputFile);
            }

            int width = colorImage.getWidth();
            int height = colorImage.getHeight();

            // Create grayscale image
            BufferedImage grayscaleImage = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);

            // Convert to grayscale pixel by pixel
            for (int y = 0; y < height; y++) {
                for (int x = 0; x < width; x++) {
                    int rgb = colorImage.getRGB(x, y);
                    int r = (rgb >> 16) & 0xFF;
                    int g = (rgb >> 8) & 0xFF;
                    int b = (rgb & 0xFF);

                    int gray = (int) (0.299 * r + 0.587 * g + 0.114 * b);
                    int grayRGB = (gray << 16) + (gray << 8) + gray;
                    grayscaleImage.setRGB(x, y, grayRGB);
                }
            }

            // Save to processed_frames directory
            File outputFile = new File("processed_frames/" + inputFile.getName());
            boolean saved = ImageIO.write(grayscaleImage, "jpg", outputFile);

            if (!saved) {
                throw new IOException("Failed to save processed image");
            }

            System.out.println("[INFO] Successfully processed: " + inputFile.getName());
            return outputFile;

        } catch (IOException e) {
            System.err.println("[ERROR] Processing failed for " + inputFile.getName() + ": " + e.getMessage());
            e.printStackTrace();
            return null;
        }
    }
}
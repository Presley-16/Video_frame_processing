package com.capstone.utils;

import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import javax.imageio.ImageIO;

import org.bytedeco.ffmpeg.global.avcodec;
import org.bytedeco.javacv.FFmpegFrameGrabber;
import org.bytedeco.javacv.FFmpegFrameRecorder;
import org.bytedeco.javacv.FFmpegLogCallback;
import org.bytedeco.javacv.Frame;
import org.bytedeco.javacv.Java2DFrameConverter;

public class VideoUtils {
    public static List<File> extractFrames(String videoFile) {
        System.out.println("[INFO] Extracting frames from video: " + videoFile);
        List<File> frames = new ArrayList<>();

        File framesDir = new File("frames");
        framesDir.mkdirs();

        try (FFmpegFrameGrabber grabber = new FFmpegFrameGrabber(videoFile)) {
            grabber.start();

            int frameNumber = 0;
            Frame frame;
            try (Java2DFrameConverter converter = new Java2DFrameConverter()) {
                while ((frame = grabber.grab()) != null) {
                    if (frame.image != null) {
                        frameNumber++;
                        String filename = String.format("frames/frame_%04d.jpg", frameNumber);
                        File outputFile = new File(filename);

                        BufferedImage bi = converter.convert(frame);
                        if (bi != null) {
                            ImageIO.write(bi, "jpg", outputFile);
                            frames.add(outputFile);

                            if (frameNumber % 10 == 0) {
                                System.out.println("[INFO] Extracted " + frameNumber + " frames...");
                            }
                        }
                    }
                }
            }
        } catch (Exception e) {
            System.err.println("[ERROR] Error extracting frames: " + e.getMessage());
            e.printStackTrace();
        }

        return frames;
    }

    public static void reconstructVideo(List<File> frames, String outputVideo) {
        if (frames.isEmpty()) {
            System.err.println("[ERROR] No frames to process!");
            return;
        }

        try {
            frames.sort(Comparator.comparing(File::getName));
            try (Java2DFrameConverter converter = new Java2DFrameConverter()) {
                BufferedImage firstImage = ImageIO.read(frames.get(0));
                if (firstImage == null) {
                    throw new IOException("Cannot read first frame");
                }

                try (FFmpegFrameRecorder recorder = new FFmpegFrameRecorder(
                        outputVideo,
                        firstImage.getWidth(),
                        firstImage.getHeight())) {

                    recorder.setVideoCodec(avcodec.AV_CODEC_ID_MPEG4);
                    recorder.setFormat("mp4");
                    recorder.setFrameRate(30);
                    // recorder.setPixelFormat(avcodec.AV_PIX_FMT_YUV420P);
                    recorder.setVideoQuality(0); // Best quality

                    // Enable FFmpeg logging
                    FFmpegLogCallback.set();

                    recorder.start();

                    int count = 0;
                    for (File frame : frames) {
                        BufferedImage img = ImageIO.read(frame);
                        if (img != null) {
                            recorder.record(converter.convert(img));
                            count++;
                            if (count % 10 == 0) {
                                System.out.println("[INFO] Processed " + count + " frames...");
                            }
                        }
                    }

                    recorder.stop();
                    recorder.release();
                }
            }

            System.out.println("[SUCCESS] Video saved as: " + outputVideo);

        } catch (Exception e) {
            System.err.println("[ERROR] Error reconstructing video: " + e.getMessage());
            e.printStackTrace();
        }
    }
}
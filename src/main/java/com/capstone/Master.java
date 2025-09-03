package com.capstone;

import java.io.File;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.ArrayList;
import java.util.List;

import com.capstone.utils.VideoUtils;

public class Master {
    private static final int PORT = 8080;
    private static final String INPUT_VIDEO = "capstone-video.mp4";
    private static final int EXPECTED_WORKERS = 4;

    public static void main(String[] args) throws IOException {
        try (ServerSocket serverSocket = new ServerSocket(PORT)) {
            System.out.println("Master started. Listening on port " + PORT);

            // Extract frames first
            List<File> frames = VideoUtils.extractFrames(INPUT_VIDEO);
            List<Socket> workers = new ArrayList<>();

            System.out.println("Waiting for " + EXPECTED_WORKERS + " workers to connect...");

            // Accept worker connections
            while (workers.size() < EXPECTED_WORKERS) {
                Socket workerSocket = serverSocket.accept();
                workers.add(workerSocket);
                System.out.println("🔗 Worker " + workers.size() + " connected: " + workerSocket.getInetAddress());
            }

            // Distribute frames to workers
            System.out.println(" Distributing frames to workers...");
            int workerIndex = 0;
            for (File frame : frames) {
                Socket worker = workers.get(workerIndex);
                sendFrameToWorker(worker, frame);
                workerIndex = (workerIndex + 1) % workers.size();
            }

            // Receive processed frames
            System.out.println("Receiving processed frames...");
            List<File> processedFrames = new ArrayList<>();
            for (int i = 0; i < frames.size(); i++) {
                File processedFrame = receiveProcessedFrame(workers.get(i % workers.size()));
                if (processedFrame != null) {
                    processedFrames.add(processedFrame);
                }
            }

            // Close all worker connections
            for (Socket worker : workers) {
                worker.close();
            }

            // Reconstruct video
            VideoUtils.reconstructVideo(processedFrames, "output.mp4");
            System.out.println("Video processing complete.");
        }
    }

    private static void sendFrameToWorker(Socket worker, File frame) throws IOException {
        ObjectOutputStream out = new ObjectOutputStream(worker.getOutputStream());
        out.writeObject(frame.getName());
        out.flush();
    }

    private static File receiveProcessedFrame(Socket worker) throws IOException {
        try {
            ObjectInputStream in = new ObjectInputStream(worker.getInputStream());
            String frameName = (String) in.readObject();
            return new File("processed_frames/" + frameName);
        } catch (ClassNotFoundException | IOException e) {
            System.err.println("Error receiving processed frame: " + e.getMessage());
            return null;
        }
    }
}
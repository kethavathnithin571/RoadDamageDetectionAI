package com.example.roaddamagedetectionai.utils;

import android.content.Context;
import android.content.res.AssetFileDescriptor;
import android.graphics.Bitmap;
import android.graphics.RectF;
import android.util.Log;
import java.util.Arrays;

import org.tensorflow.lite.Interpreter;

import java.io.BufferedReader;
import java.io.Closeable;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.MappedByteBuffer;
import java.nio.channels.FileChannel;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

public class YOLODetector implements Closeable {

    // ==========================
    // Model Information
    // ==========================
    private static final int INPUT_WIDTH = 640;
    private static final int INPUT_HEIGHT = 640;
    private static final int INPUT_CHANNELS = 3;
    private static final int NUM_CLASSES = 8;
    private static final int NUM_BOXES = 8400;
    private static final int OUTPUT_SIZE = 12;

    // ==========================
    // Thresholds
    // ==========================
    private static final float CONFIDENCE_THRESHOLD = 0.40f;
    private static final float NMS_THRESHOLD = 0.45f;

    // ==========================
    // TensorFlow Lite
    // ==========================
    private Interpreter interpreter;
    private final List<String> labels = new ArrayList<>();

    // ==========================
    // Constructor
    // ==========================
    public YOLODetector(Context context) throws IOException {

        Interpreter.Options options = new Interpreter.Options();

        options.setNumThreads(4);
        options.setUseXNNPACK(true);

        interpreter = new Interpreter(loadModel(context), options);

        Log.d("YOLO", "Input Shape: " +
                Arrays.toString(interpreter.getInputTensor(0).shape()));

        Log.d("YOLO", "Output Shape: " +
                Arrays.toString(interpreter.getOutputTensor(0).shape()));

        loadLabels(context);
    }

    // ==========================
    // Load TFLite Model
    // ==========================
    private MappedByteBuffer loadModel(Context context) throws IOException {
        AssetFileDescriptor fileDescriptor = context.getAssets().openFd("best.tflite");
        FileInputStream inputStream = new FileInputStream(fileDescriptor.getFileDescriptor());
        FileChannel fileChannel = inputStream.getChannel();
        long startOffset = fileDescriptor.getStartOffset();
        long declaredLength = fileDescriptor.getDeclaredLength();

        return fileChannel.map(FileChannel.MapMode.READ_ONLY, startOffset, declaredLength);
    }

    // ==========================
    // Load labels.txt
    // ==========================
    private void loadLabels(Context context) throws IOException {
        InputStream inputStream = context.getAssets().open("labels.txt");
        BufferedReader reader = new BufferedReader(new InputStreamReader(inputStream));
        String line;

        while ((line = reader.readLine()) != null) {
            line = line.trim();
            if (!line.isEmpty()) {
                labels.add(line);
            }
        }
        reader.close();
    }

    // ========================================================
    // Preprocess Bitmap -> Float32 Tensor (NCHW)
    // ========================================================
    private ByteBuffer preprocess(Bitmap bitmap) {
        Bitmap resizedBitmap = Bitmap.createScaledBitmap(bitmap, INPUT_WIDTH, INPUT_HEIGHT, true);
        ByteBuffer inputBuffer = ByteBuffer.allocateDirect(4 * INPUT_CHANNELS * INPUT_WIDTH * INPUT_HEIGHT);
        inputBuffer.order(ByteOrder.nativeOrder());

        int[] pixels = new int[INPUT_WIDTH * INPUT_HEIGHT];
        resizedBitmap.getPixels(pixels, 0, INPUT_WIDTH, 0, 0, INPUT_WIDTH, INPUT_HEIGHT);

        float[] red = new float[pixels.length];
        float[] green = new float[pixels.length];
        float[] blue = new float[pixels.length];

        for (int i = 0; i < pixels.length; i++) {
            int pixel = pixels[i];
            red[i] = ((pixel >> 16) & 0xFF) / 255f;
            green[i] = ((pixel >> 8) & 0xFF) / 255f;
            blue[i] = (pixel & 0xFF) / 255f;
        }

        // NCHW Layout conversion
        for (float r : red) inputBuffer.putFloat(r);
        for (float g : green) inputBuffer.putFloat(g);
        for (float b : blue) inputBuffer.putFloat(b);

        inputBuffer.rewind();
        return inputBuffer;
    }

    // ========================================================
    // Output Tensor (Shape = [1][12][8400])
    // ========================================================
    private float[][][] createOutputBuffer() {
        return new float[1][OUTPUT_SIZE][NUM_BOXES];
    }

    // ========================================================
    // Best Class Index
    // ========================================================
    private int getBestClass(float[][][] output, int box) {
        float best = -Float.MAX_VALUE;
        int bestIndex = -1;

        for (int c = 0; c < NUM_CLASSES; c++) {
            float score = output[0][4 + c][box];
            if (score > best) {
                best = score;
                bestIndex = c;
            }
        }
        return bestIndex;
    }

    // ========================================================
    // Best Confidence
    // ========================================================
    private float getBestScore(float[][][] output, int box) {
        float best = -Float.MAX_VALUE;
        for (int c = 0; c < NUM_CLASSES; c++) {
            best = Math.max(best, output[0][4 + c][box]);
        }
        return best;
    }

    // ========================================================
    // Run YOLO Detection
    // ========================================================
    public List<Detection> detect(Bitmap bitmap) {
        ByteBuffer input = preprocess(bitmap);
        float[][][] output = createOutputBuffer();

        interpreter.run(input, output);

        List<Detection> detections = new ArrayList<>();
        float scaleX = bitmap.getWidth() / (float) INPUT_WIDTH;
        float scaleY = bitmap.getHeight() / (float) INPUT_HEIGHT;

        for (int i = 0; i < NUM_BOXES; i++) {
            float confidence = getBestScore(output, i);

            if (confidence < CONFIDENCE_THRESHOLD)
                continue;

            int classIndex = getBestClass(output, i);

            if (classIndex < 0 || classIndex >= labels.size())
                continue;

            // YOLO Output decoding
            float centerX = output[0][0][i];
            float centerY = output[0][1][i];
            float width = output[0][2][i];
            float height = output[0][3][i];

            // Convert to corners
            float left = (centerX - width / 2f) * scaleX;
            float top = (centerY - height / 2f) * scaleY;
            float right = (centerX + width / 2f) * scaleX;
            float bottom = (centerY + height / 2f) * scaleY;

            RectF rect = new RectF(left, top, right, bottom);
            rect = clipBox(rect, bitmap.getWidth(), bitmap.getHeight());

            if (rect.right <= rect.left || rect.bottom <= rect.top)
                continue;

            detections.add(new Detection(rect, labels.get(classIndex), confidence));
        }

        return applyNMS(detections);
    }

    // ========================================================
    // Non-Maximum Suppression
    // ========================================================
    private List<Detection> applyNMS(List<Detection> detections) {
        List<Detection> results = new ArrayList<>();

        if (detections.isEmpty())
            return results;

        Collections.sort(detections, new Comparator<Detection>() {
            @Override
            public int compare(Detection d1, Detection d2) {
                return Float.compare(d2.getConfidence(), d1.getConfidence());
            }
        });

        boolean[] removed = new boolean[detections.size()];

        for (int i = 0; i < detections.size(); i++) {
            if (removed[i])
                continue;

            Detection current = detections.get(i);
            results.add(current);

            for (int j = i + 1; j < detections.size(); j++) {
                if (removed[j])
                    continue;

                Detection next = detections.get(j);

                // Apply NMS only for same class
                if (!current.getLabel().equals(next.getLabel()))
                    continue;

                float iou = calculateIoU(current.getBoundingBox(), next.getBoundingBox());

                if (iou > NMS_THRESHOLD) {
                    removed[j] = true;
                }
            }
        }
        return results;
    }

    // ========================================================
    // Intersection over Union
    // ========================================================
    private float calculateIoU(RectF box1, RectF box2) {
        float left = Math.max(box1.left, box2.left);
        float top = Math.max(box1.top, box2.top);
        float right = Math.min(box1.right, box2.right);
        float bottom = Math.min(box1.bottom, box2.bottom);

        float intersectionWidth = Math.max(0, right - left);
        float intersectionHeight = Math.max(0, bottom - top);
        float intersection = intersectionWidth * intersectionHeight;

        float area1 = box1.width() * box1.height();
        float area2 = box2.width() * box2.height();
        float union = area1 + area2 - intersection;

        if (union <= 0)
            return 0;

        return intersection / union;
    }

    // ========================================================
    // Clip Bounding Box
    // ========================================================
    private RectF clipBox(RectF rect, float width, float height) {
        rect.left = Math.max(0, rect.left);
        rect.top = Math.max(0, rect.top);
        rect.right = Math.min(width, rect.right);
        rect.bottom = Math.min(height, rect.bottom);
        return rect;
    }

    // ==========================
    // Close / Release Resources
    // ==========================
    @Override
    public void close() {
        release();
    }

    public void release() {
        if (interpreter != null) {
            interpreter.close();
            interpreter = null;
        }
    }

}
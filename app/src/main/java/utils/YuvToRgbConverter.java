package com.example.roaddamagedetectionai.utils;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.ImageFormat;
import android.media.Image;
import android.renderscript.Allocation;
import android.renderscript.Element;
import android.renderscript.RenderScript;
import android.renderscript.ScriptIntrinsicYuvToRGB;
import android.renderscript.Type;

import java.nio.ByteBuffer;

public class YuvToRgbConverter {
    private final RenderScript renderScript;
    private final ScriptIntrinsicYuvToRGB scriptIntrinsicYuvToRGB;

    public YuvToRgbConverter(Context context) {
        renderScript = RenderScript.create(context);
        scriptIntrinsicYuvToRGB = ScriptIntrinsicYuvToRGB.create(renderScript, Element.U8_4(renderScript));
    }

    public void yuvToRgb(Image image, Bitmap bitmap) {
        // 1. Get the Y plane buffer (the grayscale part of YUV)
        ByteBuffer yBuffer = image.getPlanes()[0].getBuffer();
        int ySize = yBuffer.remaining();
        byte[] yBytes = new byte[ySize];
        yBuffer.get(yBytes);

        // 2. Setup the allocation
        Type.Builder yuvType = new Type.Builder(renderScript, Element.U8(renderScript)).setX(ySize);
        Allocation in = Allocation.createTyped(renderScript, yuvType.create(), Allocation.USAGE_SCRIPT);

        // 3. Copy the primitive array
        in.copyFrom(yBytes); // This fixes the IllegalArgumentException

        Allocation out = Allocation.createFromBitmap(renderScript, bitmap);
        scriptIntrinsicYuvToRGB.setInput(in);
        scriptIntrinsicYuvToRGB.forEach(out);
        out.copyTo(bitmap);

        // Clean up
        in.destroy();
        out.destroy();
    }
}

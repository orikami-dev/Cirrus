package com.liskovsoft.smartyoutubetv2.common.utils;

import android.graphics.Bitmap;
import android.graphics.Color;
import android.util.Base64;

import com.google.zxing.EncodeHintType;
import com.google.zxing.WriterException;
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel;
import com.google.zxing.qrcode.encoder.ByteMatrix;
import com.google.zxing.qrcode.encoder.Encoder;

import java.io.ByteArrayOutputStream;
import java.util.Collections;

/** MOD: Cirrus: draws the QR codes on the device. The one to sign in holds the activation code: no web site has to know it. */
final class QrCode {
    /** White, in modules, asked by the standard: the screens around are dark. */
    private static final int MARGIN = 4;
    /** About the height that a web page has on a TV, less some space around. */
    private static final int SIZE = 420;

    private QrCode() {
    }

    /** The picture as a link, that Glide and a web page open without any network. */
    static String toDataLink(String text) {
        ByteArrayOutputStream png = new ByteArrayOutputStream();
        draw(encode(text)).compress(Bitmap.CompressFormat.PNG, 100, png);
        return "data:image/png;base64," + Base64.encodeToString(png.toByteArray(), Base64.NO_WRAP);
    }

    private static ByteMatrix encode(String text) {
        try {
            return Encoder.encode(text, ErrorCorrectionLevel.M, Collections.singletonMap(EncodeHintType.CHARACTER_SET, "UTF-8"))
                    .getMatrix();
        } catch (WriterException e) { // over 2300 characters
            throw new IllegalArgumentException("Too long for a QR code", e);
        }
    }

    private static Bitmap draw(ByteMatrix modules) {
        int count = modules.getWidth() + 2 * MARGIN;
        int scale = Math.max(1, SIZE / count);
        int size = count * scale;
        int[] pixels = new int[size * size];

        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) {
                int column = x / scale - MARGIN;
                int row = y / scale - MARGIN;
                boolean isDark = column >= 0 && row >= 0 && column < modules.getWidth() && row < modules.getHeight()
                        && modules.get(column, row) == 1;
                pixels[y * size + x] = isDark ? Color.BLACK : Color.WHITE;
            }
        }

        return Bitmap.createBitmap(pixels, size, size, Bitmap.Config.RGB_565);
    }
}

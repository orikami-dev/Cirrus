package dev.orikami.cirrus;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.util.Base64;

import com.google.zxing.BinaryBitmap;
import com.google.zxing.DecodeHintType;
import com.google.zxing.RGBLuminanceSource;
import com.google.zxing.Result;
import com.google.zxing.common.HybridBinarizer;
import com.google.zxing.qrcode.QRCodeReader;
import com.liskovsoft.smartyoutubetv2.common.utils.Utils;
import com.liskovsoft.smartyoutubetv2.tv.ui.signin.SignInActivity;
import com.liskovsoft.smartyoutubetv2.tv.ui.signin.SignInFragment;

import org.junit.Test;

import java.util.Collections;

/** The QR codes are drawn by the app: the one to sign in holds the activation code, which no other service has to know. */
public class QrCodeTest extends BrowsePreview {
    private static final String PNG = "data:image/png;base64,";
    private static final String SIGN_IN = "https://yt.be/activate?user_code=ABCD-EFGH&source=tv";

    @Test
    public void isDrawnInTheApp() throws Exception {
        String link = Utils.toQrCodeLink(SIGN_IN);

        assertTrue(link, link.startsWith(PNG));
        assertEquals(SIGN_IN, read(toBitmap(link)));
    }

    /** The screens are dark: without this margin a phone doesn't find the code. */
    @Test
    public void hasAWhiteMargin() {
        Bitmap picture = toBitmap(Utils.toQrCodeLink(SIGN_IN));

        int margin = 0;
        while (picture.getPixel(margin, margin) == Color.WHITE) {
            margin++;
        }
        int module = 0;
        while (picture.getPixel(margin + module, margin + module) == Color.BLACK) {
            module++;
        }
        assertEquals("four modules", 4 * module, margin);
    }

    @Test
    public void signInScreen() throws Exception {
        SignInActivity activity = launch(SignInActivity.class);
        Preview.idle(500);
        SignInFragment fragment = (SignInFragment) activity.getSupportFragmentManager().getFragments().stream()
                .filter(SignInFragment.class::isInstance).findFirst().get();

        fragment.showCode("ABCD-EFGH", "https://yt.be/activate", SIGN_IN);
        Preview.idle(1000);

        Preview.shoot(activity, "signin-qrcode");
        assertEquals(SIGN_IN, read(Preview.capture(activity.getWindow())));
    }

    private static Bitmap toBitmap(String link) {
        byte[] png = Base64.decode(link.substring(PNG.length()), Base64.DEFAULT);
        Bitmap picture = BitmapFactory.decodeByteArray(png, 0, png.length);
        assertNotNull(picture);
        return picture;
    }

    /** As the camera of a phone does. */
    private static String read(Bitmap picture) throws Exception {
        int width = picture.getWidth();
        int height = picture.getHeight();
        int[] pixels = new int[width * height];
        picture.getPixels(pixels, 0, width, 0, 0, width, height);
        Result result = new QRCodeReader().decode(
                new BinaryBitmap(new HybridBinarizer(new RGBLuminanceSource(width, height, pixels))),
                Collections.singletonMap(DecodeHintType.TRY_HARDER, true));
        return result.getText();
    }
}

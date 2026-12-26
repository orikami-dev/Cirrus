package dev.orikami.cirrus.home;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.engine.bitmap_recycle.BitmapPool;
import com.bumptech.glide.load.resource.bitmap.BitmapTransformation;
import com.bumptech.glide.load.resource.bitmap.TransformationUtils;
import com.bumptech.glide.request.target.CustomTarget;
import com.bumptech.glide.request.transition.Transition;

import java.security.MessageDigest;

import dev.orikami.cirrus.ui.Ui;

/**
 * Picture of the showcase, melted into the page on its left and at its bottom. The melting is part of the bitmap,
 * made once on the thread that reads the picture: the screen only copies it.
 */
class HeroPicture extends View {
    private static final int FADE_MS = 240;

    private final Paint mPaint = new Paint(Paint.FILTER_BITMAP_FLAG);
    private final RectF mBox = new RectF();
    private Picture mShown;
    private Picture mPrevious;
    private Picture mComing;
    private float mFade = 1;
    private ValueAnimator mAnimator;

    HeroPicture(Context context) {
        super(context);
    }

    /** @param fallback used when the first one does not exist */
    void show(String url, String fallback) {
        if (getWidth() == 0) {
            post(() -> show(url, fallback));
            return;
        }

        forget(mComing);
        mComing = new Picture(getWidth(), getHeight());
        Context context = getContext().getApplicationContext();
        Glide.with(context).asBitmap().load(url).transform(new Melt())
                .error(Glide.with(context).asBitmap().load(fallback).transform(new Melt()))
                .into(mComing);
    }

    void clear() {
        if (mAnimator != null) {
            mAnimator.cancel();
        }
        forget(mComing);
        forget(mPrevious);
        forget(mShown);
        mComing = mPrevious = mShown = null;
        invalidate();
    }

    private void onReady(Picture picture) {
        if (mAnimator != null) {
            mAnimator.cancel();
        }
        forget(mPrevious);
        mPrevious = mShown;
        mShown = picture;
        mComing = null;

        mAnimator = ValueAnimator.ofFloat(0, 1);
        mAnimator.setDuration(FADE_MS);
        mAnimator.addUpdateListener(animation -> {
            mFade = (float) animation.getAnimatedValue();
            if (mFade == 1) {
                forget(mPrevious);
                mPrevious = null;
            }
            invalidate();
        });
        mAnimator.start();
    }

    /** Glide takes the bitmap back: it must not be drawn any more. */
    private void forget(Picture picture) {
        if (picture != null) {
            picture.bitmap = null;
            Glide.with(getContext().getApplicationContext()).clear(picture);
        }
    }

    @Override
    protected void onDraw(Canvas canvas) {
        mBox.set(0, 0, getWidth(), getHeight());
        draw(canvas, mPrevious, 255);
        draw(canvas, mShown, Math.round(mFade * 255));
    }

    private void draw(Canvas canvas, Picture picture, int alpha) {
        if (picture != null && picture.bitmap != null) {
            mPaint.setAlpha(alpha);
            canvas.drawBitmap(picture.bitmap, null, mBox, mPaint);
        }
    }

    @Override
    public boolean hasOverlappingRendering() {
        return false;
    }

    private final class Picture extends CustomTarget<Bitmap> {
        Bitmap bitmap;

        Picture(int width, int height) {
            super(width, height);
        }

        @Override
        public void onResourceReady(@NonNull Bitmap resource, @Nullable Transition<? super Bitmap> transition) {
            bitmap = resource;
            onReady(this);
        }

        @Override
        public void onLoadCleared(@Nullable Drawable placeholder) {
            bitmap = null;
        }
    }

    /** Cut to the size of the view, then covered by the color of the page on the left, at the bottom and a little at the top. */
    private static final class Melt extends BitmapTransformation {
        private static final String ID = "dev.orikami.cirrus.home.HeroPicture.Melt.1";
        private final int mPage = Ui.bg();
        private final int mClear = Ui.alpha(mPage, 0);

        @Override
        protected Bitmap transform(@NonNull BitmapPool pool, @NonNull Bitmap source, int width, int height) {
            Bitmap cut = TransformationUtils.centerCrop(pool, source, width, height);
            Bitmap result = pool.get(width, height, Bitmap.Config.ARGB_8888);
            Canvas canvas = new Canvas(result);
            canvas.drawBitmap(cut, 0, 0, null);
            if (cut != source) {
                pool.put(cut);
            }

            Paint paint = new Paint();
            paint.setShader(new LinearGradient(0, 0, width * 0.62f, 0,
                    new int[]{mPage, Ui.alpha(mPage, 0xD0), Ui.alpha(mPage, 0x60), mClear}, new float[]{0, 0.3f, 0.65f, 1}, Shader.TileMode.CLAMP));
            canvas.drawRect(0, 0, width, height, paint);
            paint.setShader(new LinearGradient(0, height * 0.35f, 0, height,
                    new int[]{mClear, Ui.alpha(mPage, 0x90), mPage}, new float[]{0, 0.6f, 1}, Shader.TileMode.CLAMP));
            canvas.drawRect(0, 0, width, height, paint);
            paint.setShader(new LinearGradient(0, 0, 0, height * 0.3f, Ui.alpha(mPage, 0x70), mClear, Shader.TileMode.CLAMP)); // under the clock
            canvas.drawRect(0, 0, width, height, paint);
            return result;
        }

        @Override
        public void updateDiskCacheKey(@NonNull MessageDigest messageDigest) {
            messageDigest.update((ID + mPage).getBytes(CHARSET));
        }

        @Override
        public boolean equals(Object other) {
            return other instanceof Melt && ((Melt) other).mPage == mPage;
        }

        @Override
        public int hashCode() {
            return ID.hashCode();
        }
    }
}

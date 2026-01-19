package com.example.deempledot.CardItemsActivity;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.TypeEvaluator;
import android.animation.ValueAnimator;
import android.app.Activity;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.PointF;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.AccelerateInterpolator;
import android.widget.FrameLayout;
import android.widget.ImageView;

public class AddToCartAnimation {

    private static final int ANIMATION_DURATION = 600; // Faster for quick commerce feel

    public static void animate(Activity activity, View startView, View targetView) {
        if (activity == null || startView == null || targetView == null) return;

        // 1. Setup Flying Image
        final ImageView flyingImage = new ImageView(activity);
        try {
            startView.setDrawingCacheEnabled(true);
            Bitmap bitmap = Bitmap.createBitmap(startView.getDrawingCache());
            startView.setDrawingCacheEnabled(false);
            flyingImage.setImageBitmap(bitmap);
        } catch (Exception e) {
            flyingImage.setBackgroundColor(Color.LTGRAY);
        }

        // 2. Get Screen Coordinates
        int[] startLoc = new int[2];
        startView.getLocationOnScreen(startLoc);
        int[] targetLoc = new int[2];
        targetView.getLocationOnScreen(targetLoc);

        // 3. Add to Root Layout
        FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(startView.getWidth(), startView.getHeight());
        ViewGroup rootView = (ViewGroup) activity.getWindow().getDecorView();
        rootView.addView(flyingImage, params);

        // 4. Calculate Bezier Points (Flying DOWN to bottom bar)
        PointF startPoint = new PointF(startLoc[0], startLoc[1]);

        // Target is roughly center of the bar
        PointF endPoint = new PointF(targetLoc[0] + (targetView.getWidth() / 2f) - (startView.getWidth() / 2f), targetLoc[1] + 10);

        // Control point: Horizontal center, but slightly higher than start to give a small "toss" effect
        PointF controlPoint = new PointF((startLoc[0] + targetLoc[0]) / 2f, startLoc[1] - 100);

        // 5. Run Animation
        ValueAnimator animator = ValueAnimator.ofObject(new BezierEvaluator(controlPoint), startPoint, endPoint);
        animator.setDuration(ANIMATION_DURATION);
        animator.setInterpolator(new AccelerateInterpolator()); // Accelerate as it falls

        animator.addUpdateListener(animation -> {
            PointF point = (PointF) animation.getAnimatedValue();
            flyingImage.setX(point.x);
            flyingImage.setY(point.y);

            // Shrink as it flies
            float progress = animation.getAnimatedFraction();
            float scale = 1 - (progress * 0.7f); // Shrink to 30%
            flyingImage.setScaleX(scale);
            flyingImage.setScaleY(scale);
            flyingImage.setAlpha(1 - (progress * 0.1f));
        });

        animator.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                rootView.removeView(flyingImage);

                // Bump effect on the bottom bar
                targetView.animate()
                        .scaleX(1.05f).scaleY(1.05f)
                        .setDuration(100)
                        .withEndAction(() -> targetView.animate().scaleX(1f).scaleY(1f).setDuration(100).start())
                        .start();
            }
        });

        animator.start();
    }

    private static class BezierEvaluator implements TypeEvaluator<PointF> {
        private final PointF controlPoint;
        public BezierEvaluator(PointF controlPoint) { this.controlPoint = controlPoint; }
        @Override
        public PointF evaluate(float t, PointF startValue, PointF endValue) {
            float oneMinusT = 1 - t;
            PointF point = new PointF();
            point.x = oneMinusT * oneMinusT * startValue.x + 2 * oneMinusT * t * controlPoint.x + t * t * endValue.x;
            point.y = oneMinusT * oneMinusT * startValue.y + 2 * oneMinusT * t * controlPoint.y + t * t * endValue.y;
            return point;
        }
    }
}
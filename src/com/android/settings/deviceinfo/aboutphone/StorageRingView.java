/*
 * Copyright (C) 2026 IzumiYouka / OneirAeon
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.android.settings.deviceinfo.aboutphone;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;

/** Compact M3E circular progress gauge with rounded arc caps for storage usage. */
public class StorageRingView extends View {

    private final Paint mTrackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mProgressPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF mBounds = new RectF();
    private float mStrokeWidth;
    private float mProgress = 0f;

    public StorageRingView(Context context) {
        this(context, null);
    }

    public StorageRingView(Context context, AttributeSet attrs) {
        this(context, attrs, 0);
    }

    public StorageRingView(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        mStrokeWidth = 4f * context.getResources().getDisplayMetrics().density;

        mTrackPaint.setStyle(Paint.Style.STROKE);
        mTrackPaint.setStrokeWidth(mStrokeWidth);
        mTrackPaint.setStrokeCap(Paint.Cap.ROUND);
        mTrackPaint.setColor(0x33888888);

        mProgressPaint.setStyle(Paint.Style.STROKE);
        mProgressPaint.setStrokeWidth(mStrokeWidth);
        mProgressPaint.setStrokeCap(Paint.Cap.ROUND);
        mProgressPaint.setColor(0xFFA8C7FA);
    }

    public void setColors(int trackColor, int progressColor) {
        mTrackPaint.setColor(trackColor);
        mProgressPaint.setColor(progressColor);
        invalidate();
    }

    public void setProgress(float fraction) {
        mProgress = Math.max(0f, Math.min(1f, fraction));
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float half = mStrokeWidth / 2f;
        mBounds.set(
                getPaddingLeft() + half,
                getPaddingTop() + half,
                getWidth() - getPaddingRight() - half,
                getHeight() - getPaddingBottom() - half);
        if (mBounds.width() <= 0 || mBounds.height() <= 0) return;
        canvas.drawOval(mBounds, mTrackPaint);
        if (mProgress > 0f) {
            float sweep = Math.max(12f, 360f * mProgress);
            canvas.drawArc(mBounds, -90f, sweep, false, mProgressPaint);
        }
    }
}

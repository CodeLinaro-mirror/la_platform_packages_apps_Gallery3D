package com.cooliris.media;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.widget.FrameLayout;

// Panel to display the visual param options
public class VisualParamsPanel extends FrameLayout
{
    private Paint mPaint;

    // Class constructor
    public VisualParamsPanel(Context context, AttributeSet attrs)
    {
        super(context, attrs);
        init();
    }

    // Class constructor
    public VisualParamsPanel(Context context)
    {
        super(context);
        init();
    }

    // Initislize the menu panel
    private void init()
    {
        mPaint = new Paint();
        mPaint.setARGB(205, 0, 0, 0);
        mPaint.setAntiAlias(true);
    }

    // Setter to modify mPaint member variable
    public void setInnerPaint(Paint p)
    {
        mPaint = p;
    }

    // Draw menu panel
    @Override
    protected void dispatchDraw(Canvas canvas)
    {
        RectF panel = new RectF();
        panel.set(0,0, getMeasuredWidth(), getMeasuredHeight());
        canvas.drawRect(panel, mPaint);
        super.dispatchDraw(canvas);
    }
}


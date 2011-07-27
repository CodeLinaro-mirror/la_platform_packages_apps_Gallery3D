/*
 * Copyright (C) 2007 The Android Open Source Project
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

package com.cooliris.media;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ActivityInfo;
import android.content.Context;
import android.graphics.Color;
import android.os.Bundle;
import android.os.Handler;
import android.os.SystemClock;
import java.io.IOException;
import android.provider.MediaStore;
import android.view.Menu;
import android.view.MenuInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.View.OnClickListener;
import android.view.Window;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.SeekBar;
import android.widget.TextView;
import android.view.SurfaceView;
import com.cooliris.app.App;
import com.cooliris.app.Res;
import com.cooliris.media.R.id;
import com.cooliris.media.R.layout;

/**
 * This activity plays a video from a specified URI.
 */
public class MovieView extends Activity{
    @SuppressWarnings("unused")

    public SharedPreferences settings;
    private App mApp = null; 
    private MovieViewControl mControl;
    private VisualParamsPanel mPanel;
    private Handler mHandler;
    private SurfaceView mPreview;
    private Button mResetButton;
    private SeekBar mSeekbar;
    private int mOriginalTextColor;
    private static final String PREFS_NAME = "MyPrefsFile";
    private static final byte NONE = 0;
    private static final byte BRIGHTNESS = 1;
    private static final byte SHARPNESS = 2;
    private static final byte CONTRAST = 3;
    private static final byte HUE = 4;
    private static final byte SATURATION = 5;
    private static final byte RESETALL = 6;
    private static final int NUM_VP = 6;
    //scroll range must match the value defined in res/layout/movie_view.xml
    private static final int SCROLLRANGE = 500;
    private static final int DEFAULTLEVEL = SCROLLRANGE / 2;
    private static boolean ISRESET = true;
    private static final int DELAY = 7000;
    private int mOption;
    private TextView mCurrentValue;
    private int mLevel;
    private float mPercentLevel;
    private boolean mFinishOnCompletion;

    /*
     * allows the mPanel containing mSeekbar, button, and
     * textview to disappear from view after not being
     * in use for DELAY amount of time
     */
    private Runnable removeFromView = new Runnable()
    {
        public void run()
        {
            mPanel.setVisibility(VisualParamsPanel.GONE);
        }
    };

    // Handles changes to the seekbar
    private SeekBar.OnSeekBarChangeListener seekBarChangeListener =
                new SeekBar.OnSeekBarChangeListener()
    {
        @Override
        public void onProgressChanged(SeekBar seekBar,
                        int progress, boolean fromUser)
        {
            mLevel = getDisplayedLevel(mOption, progress);
            mPercentLevel = (float)(mLevel) / (float)SCROLLRANGE;
            mCurrentValue.setText(getOption(mOption)+ ": "+
                        Integer.toString((int)Math.round(mPercentLevel*100)));
            switch(mOption)
            {
                case NONE:
                    break;
                case SATURATION:
                    mPreview.setVisualParam(SATURATION, mPercentLevel);
                    ISRESET = false;
                    break;
                case BRIGHTNESS:
                    mPreview.setVisualParam(BRIGHTNESS, mPercentLevel);
                    ISRESET = false;
                    break;
                case HUE:
                    mPreview.setVisualParam(HUE, mPercentLevel);
                    ISRESET = false;
                    break;
                case SHARPNESS:
                    mPreview.setVisualParam(SHARPNESS, mPercentLevel);
                    ISRESET = false;
                    break;
                case CONTRAST:
                    mPreview.setVisualParam(CONTRAST, mPercentLevel);
                    ISRESET = false;
                    break;
                case RESETALL:
                    mPreview.setVisualParam(RESETALL, 0.5f);
                    for (int vp = 1; vp < NUM_VP; vp++) {
                        settings.edit().putInt(getOption(vp),
                                        DEFAULTLEVEL).commit();
                    }
                    ISRESET = true;
                    break;
                default:
                    break;
            }
        }

        @Override
        public void onStartTrackingTouch(SeekBar seekBar)
        {
            // Change the text color to red while the user drags the thumb
            mCurrentValue.setTextColor(Color.rgb(255, 48, 48));
            // if a call was made to remove the mPanel from view
            // before this call then as mOption is being adjusted
            // the mPanel will disappear from view.
            // by including the following we prevent this from occurring
            mHandler.removeCallbacks(removeFromView);
        }

        @Override
        public void onStopTrackingTouch(SeekBar seekBar)
        {
            // Reset the text color when the user releases the thumb
            //replace with code to save settings
            mCurrentValue.setTextColor(mOriginalTextColor);
            if(mOption == NONE)
                return;
            else
                settings.edit().putInt(getOption(mOption), mLevel).commit();
            //user is possibly done adjusting mOption so remove mPanel from view
            //first delay to allow user the choice to re-adjust mOption
            mHandler.postAtTime(removeFromView, SystemClock.uptimeMillis() + DELAY);
        }
    };

    @Override
    public void onCreate(Bundle icicle) {
        super.onCreate(icicle);
        mApp = new App(MovieView.this);
        setContentView(layout.movie_view);
        View rootView = findViewById(id.root);
        Intent intent = getIntent();
        mControl = new MovieViewControl(rootView, this, intent.getData()) {
            @Override
            public void onCompletion() {
                if (mFinishOnCompletion) {
                    finish();
                }
            }
        };
        if (intent.hasExtra(MediaStore.EXTRA_SCREEN_ORIENTATION)) {
            int orientation = intent.getIntExtra(
                                MediaStore.EXTRA_SCREEN_ORIENTATION,
                                ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED);
            if (orientation != getRequestedOrientation()) {
                setRequestedOrientation(orientation);
            }
        }
        mFinishOnCompletion = intent.getBooleanExtra(
                                MediaStore.EXTRA_FINISH_ON_COMPLETION, true);
        Window win = getWindow();
        WindowManager.LayoutParams winParams = win.getAttributes();
        winParams.buttonBrightness =
                WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_OFF;
        win.setAttributes(winParams);

        mPreview = (SurfaceView) findViewById(id.surface_view);

        /*menu code*/
        //get id's
        mCurrentValue = (TextView)findViewById(R.id.currentvalue);
        mSeekbar = (SeekBar)findViewById(R.id.seek);
        mResetButton = (Button)findViewById(R.id.button);
        mPanel = (VisualParamsPanel)findViewById(R.id.visualparams_panel);
        mHandler = new Handler();

        mSeekbar.setOnSeekBarChangeListener(seekBarChangeListener);
        settings = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        mOption = NONE;

        mOriginalTextColor = mCurrentValue.getCurrentTextColor();

        mResetButton = (Button) findViewById(R.id.button);
        mResetButton.setOnClickListener(
                new OnClickListener()
                {
                    /*resets all mOptions back to default value*/
                    public void onClick(View v)
                    {
                    // if a call was made to remove the mPanel from view
                    // before this call then as mOption is being adjusted
                    // the mPanel will disappear from view.
                    // by including the following we prevent this from occurring
                    mHandler.removeCallbacks(removeFromView);
                    settings.edit().clear().commit();
                    int seekmLevel = getSeekLevel(mOption, DEFAULTLEVEL);
                    mSeekbar.setProgress(seekmLevel);

                    /*notify user of change to default 50% by changing text view*/
                    mCurrentValue.setText(getOption(mOption)+ ": 50");
                    //user is possibly done adjusting mOption so remove
                    //mPanel from view
                    //first delay to allow user the choice to re-adjust mOption
                    mHandler.postAtTime(removeFromView,
                                        SystemClock.uptimeMillis() + DELAY);
                    }
                }
        );
        mPanel.setVisibility(VisualParamsPanel.GONE);
    }

    /*view code*/
    /*only useful to prevent need for multiple switch cases*/
    private String getOption(int op)
    {
        switch(op)
        {
            case RESETALL:
                return "Reset";
            case SATURATION:
                return "Saturation";
            case BRIGHTNESS:
                return "Brightness";
            case HUE:
                return "Hue";
            case SHARPNESS:
                return "Sharpening";
            case CONTRAST:
                return "Contrast";
            case NONE:
            default:
                return "";
        }
    }

    private int getDisplayedLevel(int op, int seekmLevel)
    {
        if(op == NONE)
            return 0;
        return seekmLevel;
    }

    private int getSeekLevel(int op, int tvmLevel)
    {
        if(op == NONE)
            return 0;
        return tvmLevel;
    }

    public boolean onCreateOptionsMenu(Menu menu)
    {
        super.onCreateOptionsMenu(menu);
        //get inflater from activity class
        MenuInflater inflater = getMenuInflater();
        //merge our menu from menu.xml with menu passed in
        inflater.inflate(R.menu.menu, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item)
    {
        mHandler.removeCallbacks(removeFromView);
        switch (item.getItemId())
        {
            case R.id.saturation:
                mOption = SATURATION;
                break;
            case R.id.brightness:
                mOption = BRIGHTNESS;
                break;
            case R.id.hue:
                mOption = HUE;
                break;
            case R.id.sharpness:
                mOption = SHARPNESS;
                break;
            case R.id.contrast:
                mOption = CONTRAST;
                break;
            case R.id.resetall:
                mOption = RESETALL;
                ISRESET = true;
                mHandler.postAtTime(removeFromView,
                                    SystemClock.uptimeMillis());
                break;
            default:
                return super.onOptionsItemSelected(item);
        }

        if(ISRESET)
            mLevel = DEFAULTLEVEL;
        else
            mLevel = settings.getInt(getOption(mOption), DEFAULTLEVEL);

        mPercentLevel = (float)(mLevel) / (float)SCROLLRANGE;
        mSeekbar.setProgress(getSeekLevel(mOption, mLevel));
        mCurrentValue.setText(getOption(mOption)+ ": "+
                        Integer.toString((int)Math.round(mPercentLevel*100)));
        mPanel.setVisibility(VisualParamsPanel.VISIBLE);
        mHandler.postAtTime(removeFromView,
                            SystemClock.uptimeMillis() + DELAY);
        return true;
    }

    @Override
    public void onPause() {
        super.onPause();
        mControl.onPause();
        mApp.onPause();
    }

    @Override
    public void onResume() {
        super.onResume();
        mControl.onResume();
        mApp.onResume();
    }

    @Override
    public void onDestroy() {
        mControl.onDestroy();
        mApp.shutdown();
        super.onDestroy();
    }
}

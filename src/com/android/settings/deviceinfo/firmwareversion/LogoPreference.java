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

package com.android.settings.deviceinfo.firmwareversion;

import android.content.Context;
import android.util.AttributeSet;

import androidx.preference.Preference;

import com.android.settings.R;
import com.android.settingslib.widget.GroupSectionDividerMixin;

/** Unwrapped header logo preference shown at the top of Android version settings. */
public class LogoPreference extends Preference implements GroupSectionDividerMixin {

    public LogoPreference(Context context) {
        super(context);
        setup();
    }

    public LogoPreference(Context context, AttributeSet attrs) {
        super(context, attrs);
        setup();
    }

    private void setup() {
        setLayoutResource(R.layout.crdroid_logo);
        setSelectable(false);
        setPersistent(false);
    }
}

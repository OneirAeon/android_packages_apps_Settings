/*
 * Copyright (C) 2020 abcduwhatever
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

package com.android.settings.gestures;

import android.content.ContentResolver;
import android.content.Context;
import android.os.Bundle;
import android.os.UserHandle;
import android.provider.SearchIndexableResource;
import android.provider.Settings;
import android.text.TextUtils;

import androidx.preference.ListPreference;
import androidx.preference.Preference;

import com.android.internal.logging.nano.MetricsProto;
import com.android.settings.R;
import com.android.settings.search.BaseSearchIndexProvider;
import com.android.settingslib.search.SearchIndexable;
import com.crdroid.settings.preferences.SystemSettingSwitchPreference;
import com.crdroid.settings.ui.ExpressivePreferenceFragment;

import java.util.ArrayList;
import java.util.List;

@SearchIndexable
public class GestureTweaksSettings extends ExpressivePreferenceFragment
        implements Preference.OnPreferenceChangeListener {

    private static final int ACTION_APP = 4;

    private ListPreference mLeftSwipeActions;
    private ListPreference mRightSwipeActions;
    private Preference mLeftSwipeAppSelection;
    private Preference mRightSwipeAppSelection;
    private ListPreference mLeftVerticalSwipeActions;
    private ListPreference mRightVerticalSwipeActions;
    private Preference mLeftVerticalSwipeAppSelection;
    private Preference mRightVerticalSwipeAppSelection;
    private SystemSettingSwitchPreference mExtendedSwipe;

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        addPreferencesFromResource(R.xml.gesture_nav_tweaks);

        final ContentResolver resolver = getActivity().getContentResolver();

        mExtendedSwipe = (SystemSettingSwitchPreference) findPreference("back_swipe_extended");
        boolean extendedSwipe = Settings.System.getIntForUser(resolver,
                Settings.System.BACK_SWIPE_EXTENDED, 0,
                UserHandle.USER_CURRENT) != 0;
        mExtendedSwipe.setChecked(extendedSwipe);
        mExtendedSwipe.setOnPreferenceChangeListener(this);

        int leftSwipeActions = Settings.System.getIntForUser(resolver,
                Settings.System.LEFT_LONG_BACK_SWIPE_ACTION, 0,
                UserHandle.USER_CURRENT);
        mLeftSwipeActions = (ListPreference) findPreference("left_swipe_actions");
        mLeftSwipeActions.setValue(Integer.toString(leftSwipeActions));
        mLeftSwipeActions.setSummary(mLeftSwipeActions.getEntry());
        mLeftSwipeActions.setOnPreferenceChangeListener(this);

        int rightSwipeActions = Settings.System.getIntForUser(resolver,
                Settings.System.RIGHT_LONG_BACK_SWIPE_ACTION, 0,
                UserHandle.USER_CURRENT);
        mRightSwipeActions = (ListPreference) findPreference("right_swipe_actions");
        mRightSwipeActions.setValue(Integer.toString(rightSwipeActions));
        mRightSwipeActions.setSummary(mRightSwipeActions.getEntry());
        mRightSwipeActions.setOnPreferenceChangeListener(this);

        mLeftSwipeAppSelection = findPreference("left_swipe_app_action");
        mLeftSwipeAppSelection.setVisible(leftSwipeActions == ACTION_APP);

        mRightSwipeAppSelection = findPreference("right_swipe_app_action");
        mRightSwipeAppSelection.setVisible(rightSwipeActions == ACTION_APP);

        int leftVerticalSwipeActions = Settings.System.getIntForUser(resolver,
                Settings.System.LEFT_VERTICAL_BACK_SWIPE_ACTION, 0,
                UserHandle.USER_CURRENT);
        mLeftVerticalSwipeActions = (ListPreference) findPreference("left_vertical_swipe_actions");
        mLeftVerticalSwipeActions.setValue(Integer.toString(leftVerticalSwipeActions));
        mLeftVerticalSwipeActions.setSummary(mLeftVerticalSwipeActions.getEntry());
        mLeftVerticalSwipeActions.setEnabled(extendedSwipe);
        mLeftVerticalSwipeActions.setOnPreferenceChangeListener(this);

        int rightVerticalSwipeActions = Settings.System.getIntForUser(resolver,
                Settings.System.RIGHT_VERTICAL_BACK_SWIPE_ACTION, 0,
                UserHandle.USER_CURRENT);
        mRightVerticalSwipeActions =
                (ListPreference) findPreference("right_vertical_swipe_actions");
        mRightVerticalSwipeActions.setValue(Integer.toString(rightVerticalSwipeActions));
        mRightVerticalSwipeActions.setSummary(mRightVerticalSwipeActions.getEntry());
        mRightVerticalSwipeActions.setEnabled(extendedSwipe);
        mRightVerticalSwipeActions.setOnPreferenceChangeListener(this);

        mLeftVerticalSwipeAppSelection = findPreference("left_vertical_swipe_app_action");
        mLeftVerticalSwipeAppSelection.setVisible(
                extendedSwipe && leftVerticalSwipeActions == ACTION_APP);

        mRightVerticalSwipeAppSelection = findPreference("right_vertical_swipe_app_action");
        mRightVerticalSwipeAppSelection.setVisible(
                extendedSwipe && rightVerticalSwipeActions == ACTION_APP);

        customAppCheck();
    }

    @Override
    public boolean onPreferenceChange(Preference preference, Object newValue) {
        if (preference == mLeftSwipeActions) {
            int leftSwipeActions = Integer.parseInt((String) newValue);
            Settings.System.putIntForUser(getContentResolver(),
                    Settings.System.LEFT_LONG_BACK_SWIPE_ACTION, leftSwipeActions,
                    UserHandle.USER_CURRENT);
            int index = mLeftSwipeActions.findIndexOfValue((String) newValue);
            if (index >= 0) {
                mLeftSwipeActions.setSummary(mLeftSwipeActions.getEntries()[index]);
            }
            mLeftSwipeAppSelection.setVisible(leftSwipeActions == ACTION_APP);
            actionPreferenceReload();
            customAppCheck();
            return true;
        } else if (preference == mRightSwipeActions) {
            int rightSwipeActions = Integer.parseInt((String) newValue);
            Settings.System.putIntForUser(getContentResolver(),
                    Settings.System.RIGHT_LONG_BACK_SWIPE_ACTION, rightSwipeActions,
                    UserHandle.USER_CURRENT);
            int index = mRightSwipeActions.findIndexOfValue((String) newValue);
            if (index >= 0) {
                mRightSwipeActions.setSummary(mRightSwipeActions.getEntries()[index]);
            }
            mRightSwipeAppSelection.setVisible(rightSwipeActions == ACTION_APP);
            actionPreferenceReload();
            customAppCheck();
            return true;
        } else if (preference == mLeftVerticalSwipeActions) {
            int leftVerticalSwipeActions = Integer.parseInt((String) newValue);
            Settings.System.putIntForUser(getContentResolver(),
                    Settings.System.LEFT_VERTICAL_BACK_SWIPE_ACTION, leftVerticalSwipeActions,
                    UserHandle.USER_CURRENT);
            int index = mLeftVerticalSwipeActions.findIndexOfValue((String) newValue);
            if (index >= 0) {
                mLeftVerticalSwipeActions.setSummary(mLeftVerticalSwipeActions.getEntries()[index]);
            }
            mLeftVerticalSwipeAppSelection.setVisible(
                    mExtendedSwipe.isChecked() && leftVerticalSwipeActions == ACTION_APP);
            customAppCheck();
            return true;
        } else if (preference == mRightVerticalSwipeActions) {
            int rightVerticalSwipeActions = Integer.parseInt((String) newValue);
            Settings.System.putIntForUser(getContentResolver(),
                    Settings.System.RIGHT_VERTICAL_BACK_SWIPE_ACTION, rightVerticalSwipeActions,
                    UserHandle.USER_CURRENT);
            int index = mRightVerticalSwipeActions.findIndexOfValue((String) newValue);
            if (index >= 0) {
                mRightVerticalSwipeActions.setSummary(
                        mRightVerticalSwipeActions.getEntries()[index]);
            }
            mRightVerticalSwipeAppSelection.setVisible(
                    mExtendedSwipe.isChecked() && rightVerticalSwipeActions == ACTION_APP);
            customAppCheck();
            return true;
        } else if (preference == mExtendedSwipe) {
            boolean enabled = (Boolean) newValue;
            mExtendedSwipe.setChecked(enabled);
            mLeftVerticalSwipeActions.setEnabled(enabled);
            mRightVerticalSwipeActions.setEnabled(enabled);
            mLeftVerticalSwipeAppSelection.setVisible(
                    enabled && String.valueOf(ACTION_APP).equals(
                            mLeftVerticalSwipeActions.getValue()));
            mRightVerticalSwipeAppSelection.setVisible(
                    enabled && String.valueOf(ACTION_APP).equals(
                            mRightVerticalSwipeActions.getValue()));
            return true;
        }
        return false;
    }

    @Override
    public void onResume() {
        super.onResume();
        actionPreferenceReload();
        customAppCheck();
    }

    @Override
    public void onPause() {
        super.onPause();
        actionPreferenceReload();
        customAppCheck();
    }

    private void actionPreferenceReload() {
        int leftSwipeActions = Settings.System.getIntForUser(getContentResolver(),
                Settings.System.LEFT_LONG_BACK_SWIPE_ACTION, 0,
                UserHandle.USER_CURRENT);
        int rightSwipeActions = Settings.System.getIntForUser(getContentResolver(),
                Settings.System.RIGHT_LONG_BACK_SWIPE_ACTION, 0,
                UserHandle.USER_CURRENT);

        mLeftSwipeActions.setValue(Integer.toString(leftSwipeActions));
        mLeftSwipeActions.setSummary(mLeftSwipeActions.getEntry());

        mRightSwipeActions.setValue(Integer.toString(rightSwipeActions));
        mRightSwipeActions.setSummary(mRightSwipeActions.getEntry());

        mLeftSwipeAppSelection.setVisible(leftSwipeActions == ACTION_APP);
        mRightSwipeAppSelection.setVisible(rightSwipeActions == ACTION_APP);

        int leftVerticalSwipeActions = Settings.System.getIntForUser(getContentResolver(),
                Settings.System.LEFT_VERTICAL_BACK_SWIPE_ACTION, 0,
                UserHandle.USER_CURRENT);
        int rightVerticalSwipeActions = Settings.System.getIntForUser(getContentResolver(),
                Settings.System.RIGHT_VERTICAL_BACK_SWIPE_ACTION, 0,
                UserHandle.USER_CURRENT);

        mLeftVerticalSwipeActions.setValue(Integer.toString(leftVerticalSwipeActions));
        mLeftVerticalSwipeActions.setSummary(mLeftVerticalSwipeActions.getEntry());

        mRightVerticalSwipeActions.setValue(Integer.toString(rightVerticalSwipeActions));
        mRightVerticalSwipeActions.setSummary(mRightVerticalSwipeActions.getEntry());

        mLeftVerticalSwipeAppSelection.setVisible(
                mExtendedSwipe.isChecked() && leftVerticalSwipeActions == ACTION_APP);
        mRightVerticalSwipeAppSelection.setVisible(
                mExtendedSwipe.isChecked() && rightVerticalSwipeActions == ACTION_APP);
    }

    private void customAppCheck() {
        setAppSummary(mLeftSwipeAppSelection, Settings.System.LEFT_LONG_BACK_SWIPE_APP_FR_ACTION);
        setAppSummary(mRightSwipeAppSelection, Settings.System.RIGHT_LONG_BACK_SWIPE_APP_FR_ACTION);
        setAppSummary(mLeftVerticalSwipeAppSelection,
                Settings.System.LEFT_VERTICAL_BACK_SWIPE_APP_FR_ACTION);
        setAppSummary(mRightVerticalSwipeAppSelection,
                Settings.System.RIGHT_VERTICAL_BACK_SWIPE_APP_FR_ACTION);
    }

    private void setAppSummary(Preference pref, String settingKey) {
        String label = Settings.System.getStringForUser(
                getContentResolver(), settingKey, UserHandle.USER_CURRENT);
        if (TextUtils.isEmpty(label)) {
            pref.setSummary(R.string.swipe_app_select_summary);
        } else {
            pref.setSummary(label);
        }
    }

    @Override
    public int getMetricsCategory() {
        return MetricsProto.MetricsEvent.CRDROID_SETTINGS;
    }

    public static final SearchIndexProvider SEARCH_INDEX_DATA_PROVIDER =
            new BaseSearchIndexProvider() {
                @Override
                public List<SearchIndexableResource> getXmlResourcesToIndex(Context context,
                        boolean enabled) {
                    ArrayList<SearchIndexableResource> result = new ArrayList<>();
                    SearchIndexableResource sir = new SearchIndexableResource(context);
                    sir.xmlResId = R.xml.gesture_nav_tweaks;
                    result.add(sir);
                    return result;
                }
            };
}

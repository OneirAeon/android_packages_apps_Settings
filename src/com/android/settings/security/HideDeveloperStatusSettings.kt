/*
 * Copyright (C) 2021 AOSP-Krypton Project
 *           (C) 2022 Nameless-AOSP Project
 *           (C) 2022 Paranoid Android
 *           (C) 2023 Evolution X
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

package com.android.settings.security

import com.android.internal.util.crdroid.HideDeveloperStatusUtils
import com.android.settings.R

class HideDeveloperStatusSettings : AppToggleListFragment() {

    private val hideDeveloperStatusUtils = HideDeveloperStatusUtils()

    override fun getTitleResId(): Int = R.string.hide_developer_status_title

    override fun syncInitialUsers() {
        for (info in userInfos) {
            hideDeveloperStatusUtils.setApps(requireContext(), info.id)
        }
    }

    override fun getInitialCheckedList(): List<String> =
        HideDeveloperStatusUtils.getApps(requireContext()).toList()

    override fun onAppToggle(packageName: String, checked: Boolean) {
        for (info in userInfos) {
            if (checked) {
                hideDeveloperStatusUtils.addApp(requireContext(), packageName, info.id)
            } else {
                hideDeveloperStatusUtils.removeApp(requireContext(), packageName, info.id)
            }
        }
        runCatching { activityManager.forceStopPackage(packageName) }
    }
}

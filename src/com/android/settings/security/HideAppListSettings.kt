/*
 * Copyright (C) 2024 TheParasiteProject
 * Copyright (C) 2026 OneirAeon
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

import com.android.internal.util.crdroid.HideAppListUtils
import com.android.settings.R

class HideAppListSettings : AppToggleListFragment() {

    private val hideAppListUtils = HideAppListUtils()

    override fun getTitleResId(): Int = R.string.hide_applist_title

    override fun syncInitialUsers() {
        for (info in userInfos) {
            hideAppListUtils.setApps(requireContext(), info.id)
        }
    }

    override fun getInitialCheckedList(): List<String> =
        HideAppListUtils.getApps(requireContext()).toList()

    override fun onAppToggle(packageName: String, checked: Boolean) {
        for (info in userInfos) {
            if (checked) {
                hideAppListUtils.addApp(requireContext(), packageName, info.id)
            } else {
                hideAppListUtils.removeApp(requireContext(), packageName, info.id)
            }
        }
    }
}

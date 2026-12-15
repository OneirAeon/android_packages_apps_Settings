/*
 * Copyright (C) 2021 AOSP-Krypton Project
 *           (C) 2022 Nameless-AOSP Project
 *           (C) 2022 Paranoid Android
 *           (C) 2026 OneirAeon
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

import android.annotation.SuppressLint
import android.app.ActivityManager
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.content.pm.UserInfo
import android.graphics.drawable.Drawable
import android.os.Bundle
import android.os.UserManager
import android.view.Menu
import android.view.MenuInflater
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup
import android.widget.CheckBox
import android.widget.ImageView
import android.widget.SearchView
import android.widget.TextView
import androidx.core.view.ViewCompat
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.android.settings.R
import com.crdroid.settings.ui.ExpressivePalette
import com.google.android.material.appbar.AppBarLayout

abstract class AppToggleListFragment : Fragment(R.layout.app_toggle_list_layout) {

    protected lateinit var activityManager: ActivityManager
    protected lateinit var packageManager: PackageManager
    protected lateinit var userManager: UserManager
    protected lateinit var userInfos: List<UserInfo>

    private lateinit var recyclerView: RecyclerView
    private lateinit var adapter: AppListAdapter
    private var packageList: List<PackageInfo> = emptyList()
    private var appBarLayout: AppBarLayout? = null
    private var searchText = ""
    private var showSystem = false
    private var optionsMenu: Menu? = null

    protected abstract fun getTitleResId(): Int
    protected abstract fun getInitialCheckedList(): List<String>
    protected abstract fun onAppToggle(packageName: String, checked: Boolean)
    protected open fun syncInitialUsers() = Unit

    override fun onStart() {
        super.onStart()
        updateOptionsMenu()
        activity?.invalidateOptionsMenu()
    }

    @SuppressLint("QueryPermissionsNeeded")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setHasOptionsMenu(true)
        requireActivity().setTitle(getTitleResId())
        appBarLayout = requireActivity().findViewById(R.id.app_bar)
        activityManager = requireContext().getSystemService(ActivityManager::class.java)!!
        packageManager = requireContext().packageManager
        packageList = packageManager.getInstalledPackages(PackageManager.MATCH_ANY_USER)
        userManager = UserManager.get(requireContext())
        userInfos = userManager.users
        syncInitialUsers()
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        adapter = AppListAdapter()
        recyclerView = view.requireViewById<RecyclerView>(R.id.apps_list).apply {
            layoutManager = LinearLayoutManager(context)
            adapter = this@AppToggleListFragment.adapter
        }
        ExpressivePalette.styleSegmentedList(view, recyclerView)
        refreshList()
    }

    override fun onCreateOptionsMenu(menu: Menu, inflater: MenuInflater) {
        optionsMenu = menu
        inflater.inflate(R.menu.app_toggle_list_menu, menu)
        updateOptionsMenu()

        val searchMenuItem = menu.findItem(R.id.search)
        searchMenuItem.setOnActionExpandListener(object : MenuItem.OnActionExpandListener {
            override fun onMenuItemActionExpand(item: MenuItem): Boolean {
                appBarLayout?.setExpanded(false, false)
                ViewCompat.setNestedScrollingEnabled(recyclerView, false)
                return true
            }

            override fun onMenuItemActionCollapse(item: MenuItem): Boolean {
                appBarLayout?.setExpanded(false, false)
                ViewCompat.setNestedScrollingEnabled(recyclerView, true)
                return true
            }
        })

        val searchView = searchMenuItem.actionView as SearchView
        searchView.queryHint = getString(R.string.search_settings)
        searchView.setOnQueryTextListener(object : SearchView.OnQueryTextListener {
            override fun onQueryTextSubmit(query: String) = false

            override fun onQueryTextChange(newText: String): Boolean {
                searchText = newText
                refreshList()
                return true
            }
        })
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        when (item.itemId) {
            R.id.show_system -> {
                showSystem = true
                updateOptionsMenu()
                refreshList()
                return true
            }
            R.id.hide_system -> {
                showSystem = false
                updateOptionsMenu()
                refreshList()
                return true
            }
        }
        return super.onOptionsItemSelected(item)
    }

    private fun updateOptionsMenu() {
        optionsMenu?.let { menu ->
            menu.findItem(R.id.show_system)?.isVisible = !showSystem
            menu.findItem(R.id.hide_system)?.isVisible = showSystem
        }
    }

    private fun refreshList() {
        val checkedSet = getInitialCheckedList().toSet()
        val list = packageList
            .asSequence()
            .filter { pkg ->
                val appInfo = pkg.applicationInfo ?: return@filter false
                if (!showSystem && (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0) {
                    return@filter false
                }
                true
            }
            .map { pkg ->
                val appInfo = pkg.applicationInfo!!
                AppItem(
                    packageName = pkg.packageName,
                    label = appInfo.loadLabel(packageManager).toString(),
                    icon = appInfo.loadIcon(packageManager),
                )
            }
            .filter { item ->
                searchText.isBlank() ||
                    item.label.contains(searchText, ignoreCase = true) ||
                    item.packageName.contains(searchText, ignoreCase = true)
            }
            .sortedWith(
                compareByDescending<AppItem> { it.packageName in checkedSet }
                    .thenBy { it.label.lowercase() }
            )
            .toList()
        adapter.submitList(list) {
            recyclerView.invalidateItemDecorations()
        }
    }

    private data class AppItem(
        val packageName: String,
        val label: String,
        val icon: Drawable,
    )

    private inner class AppListViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val icon: ImageView = itemView.requireViewById(R.id.icon)
        val label: TextView = itemView.requireViewById(R.id.label)
        val packageName: TextView = itemView.requireViewById(R.id.packageName)
        val checkBox: CheckBox = itemView.requireViewById(R.id.checkBox)
    }

    private inner class AppListAdapter : ListAdapter<AppItem, AppListViewHolder>(itemCallback) {
        private val selectedIndices = mutableSetOf<String>()
        private var initialList = getInitialCheckedList().toMutableList()

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): AppListViewHolder =
            AppListViewHolder(
                layoutInflater.inflate(R.layout.app_toggle_list_item, parent, false)
            )

        override fun onBindViewHolder(holder: AppListViewHolder, position: Int) {
            val item = getItem(position)
            holder.label.text = item.label
            holder.packageName.text = item.packageName
            holder.icon.setImageDrawable(item.icon)
            holder.checkBox.isChecked = item.packageName in selectedIndices
            holder.itemView.setOnClickListener {
                val nowChecked = if (item.packageName in selectedIndices) {
                    selectedIndices.remove(item.packageName)
                    false
                } else {
                    selectedIndices.add(item.packageName)
                    true
                }
                holder.checkBox.isChecked = nowChecked
                onAppToggle(item.packageName, nowChecked)
            }
        }

        override fun submitList(list: List<AppItem>?) {
            initialList = getInitialCheckedList().toMutableList()
            selectedIndices.clear()
            selectedIndices.addAll(initialList)
            super.submitList(list)
        }
    }

    companion object {
        private val itemCallback = object : DiffUtil.ItemCallback<AppItem>() {
            override fun areItemsTheSame(oldInfo: AppItem, newInfo: AppItem): Boolean =
                oldInfo.packageName == newInfo.packageName

            override fun areContentsTheSame(oldInfo: AppItem, newInfo: AppItem): Boolean =
                oldInfo.packageName == newInfo.packageName && oldInfo.label == newInfo.label
        }
    }
}

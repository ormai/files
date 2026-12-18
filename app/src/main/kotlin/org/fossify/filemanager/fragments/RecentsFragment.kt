package org.fossify.filemanager.fragments

import android.content.ContentResolver
import android.content.Context
import android.os.Bundle
import android.provider.MediaStore.Files
import android.provider.MediaStore.Files.FileColumns
import android.util.AttributeSet
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.fossify.commons.compose.theme.AppThemeSurface
import org.fossify.commons.extensions.areSystemAnimationsEnabled
import org.fossify.commons.extensions.getDoesFilePathExist
import org.fossify.commons.extensions.getFilenameFromPath
import org.fossify.commons.extensions.getLongValue
import org.fossify.commons.extensions.getStringValue
import org.fossify.commons.extensions.normalizeString
import org.fossify.commons.extensions.showErrorToast
import org.fossify.commons.helpers.VIEW_TYPE_GRID
import org.fossify.commons.helpers.VIEW_TYPE_LIST
import org.fossify.commons.helpers.ensureBackgroundThread
import org.fossify.commons.models.FileDirItem
import org.fossify.commons.views.MyGridLayoutManager
import org.fossify.commons.views.MyRecyclerView
import org.fossify.filemanager.activities.MainActivity
import org.fossify.filemanager.activities.SimpleActivity
import org.fossify.filemanager.adapters.ItemsAdapter
import org.fossify.filemanager.databinding.RecentsFragmentBinding
import org.fossify.filemanager.extensions.config
import org.fossify.filemanager.extensions.isPathInHiddenFolder
import org.fossify.filemanager.helpers.MAX_COLUMN_COUNT
import org.fossify.filemanager.interfaces.ItemOperationsListener
import org.fossify.filemanager.models.ListItem
import org.fossify.filemanager.ui.recents.RecentsScreen
import org.fossify.filemanager.ui.recents.RecentsUiState
import java.io.File

class RecentsFragment(context: Context, attributeSet: AttributeSet) :
    MyViewPagerFragment<MyViewPagerFragment.RecentsInnerBinding>(context, attributeSet),
    ItemOperationsListener {

    companion object {
        private const val RECENTS_LIMIT = 50
    }

    private var filesIgnoringSearch = ArrayList<ListItem>()
    private var lastSearchedText = ""
    private var zoomListener: MyRecyclerView.MyZoomListener? = null
    private var recyclerView: MyRecyclerView? = null

    private var uiState by mutableStateOf(RecentsUiState())

    override fun onFinishInflate() {
        super.onFinishInflate()
        val binding = RecentsFragmentBinding.bind(this)
        innerBinding = RecentsInnerBinding(binding)
        binding.recentsComposeView.setContent {
            AppThemeSurface {
                RecentsScreen(
                    state = uiState,
                    onRefresh = { refreshFragment() },
                    onSetupRecyclerView = { rv ->
                        setupRecyclerView(rv)
                    },
                )
            }
        }
    }

    private fun setupRecyclerView(rv: MyRecyclerView) {
        if (recyclerView != rv) {
            recyclerView = rv
            rv.clipToPadding = false
            rv.setPadding(0, context.resources.getDimensionPixelSize(org.fossify.commons.R.dimen.medium_margin), 0, 0)
            if (context.areSystemAnimationsEnabled) {
                rv.scheduleLayoutAnimation()
            }
            setupLayoutManager()
            if (filesIgnoringSearch.isNotEmpty()) {
                addItems(filesIgnoringSearch, true)
            }
        }
    }

    override fun setupFragment(activity: SimpleActivity) {
        if (this.activity == null) {
            this.activity = activity
        }
        refreshFragment()
    }

    override fun refreshFragment() {
        uiState = uiState.copy(isRefreshing = true)
        ensureBackgroundThread {
            getRecents { recents ->
                activity?.runOnUiThread {
                    filesIgnoringSearch = recents
                    uiState = uiState.copy(
                        items = recents,
                        isRefreshing = false,
                    )
                    addItems(recents, false)

                    if (context != null && currentViewType != context!!.config.getFolderViewType("")) {
                        setupLayoutManager()
                    }
                }
            }
        }
    }

    private fun addItems(recents: ArrayList<ListItem>, forceRefresh: Boolean) {
        val rv = recyclerView ?: return
        if (!forceRefresh && recents.hashCode() == (rv.adapter as? ItemsAdapter)?.listItems.hashCode()) {
            return
        }

        ItemsAdapter(activity as SimpleActivity, recents, this, rv, isPickMultipleIntent, null, false) {
            clickedPath((it as FileDirItem).path)
        }.apply {
            setupZoomListener(zoomListener)
            rv.adapter = this
        }

        if (context.areSystemAnimationsEnabled) {
            rv.scheduleLayoutAnimation()
        }
    }

    override fun onResume(textColor: Int) {
        getRecyclerAdapter()?.apply {
            updatePrimaryColor()
            updateTextColor(textColor)
            initDrawables()
        }

        uiState = uiState.copy(
            isSwipeRefreshEnabled = lastSearchedText.isEmpty() && activity?.config?.enablePullToRefresh != false,
        )
    }

    private fun setupLayoutManager() {
        val rv = recyclerView ?: return
        if (rv.layoutManager !is MyGridLayoutManager) {
            rv.layoutManager = MyGridLayoutManager(context, 1)
        }

        if (context!!.config.getFolderViewType("") == VIEW_TYPE_GRID) {
            currentViewType = VIEW_TYPE_GRID
            setupGridLayoutManager()
        } else {
            currentViewType = VIEW_TYPE_LIST
            setupListLayoutManager()
        }

        @Suppress("UNCHECKED_CAST")
        val oldItems = ((rv.adapter as? ItemsAdapter)?.listItems?.toMutableList() as? ArrayList<ListItem>) ?: filesIgnoringSearch
        rv.adapter = null
        initZoomListener()
        addItems(oldItems, true)
    }

    private fun setupGridLayoutManager() {
        val rv = recyclerView ?: return
        val layoutManager = rv.layoutManager as? MyGridLayoutManager ?: return
        layoutManager.spanCount = context?.config?.fileColumnCnt ?: 3
    }

    private fun setupListLayoutManager() {
        val rv = recyclerView ?: return
        val layoutManager = rv.layoutManager as? MyGridLayoutManager ?: return
        layoutManager.spanCount = 1
        zoomListener = null
    }

    private fun initZoomListener() {
        val rv = recyclerView ?: return
        if (context?.config?.getFolderViewType("") == VIEW_TYPE_GRID) {
            val layoutManager = rv.layoutManager as? MyGridLayoutManager ?: return
            zoomListener = object : MyRecyclerView.MyZoomListener {
                override fun zoomIn() {
                    if (layoutManager.spanCount > 1) {
                        reduceColumnCount()
                        getRecyclerAdapter()?.finishActMode()
                    }
                }

                override fun zoomOut() {
                    if (layoutManager.spanCount < MAX_COLUMN_COUNT) {
                        increaseColumnCount()
                        getRecyclerAdapter()?.finishActMode()
                    }
                }
            }
        } else {
            zoomListener = null
        }
    }

    private fun getRecents(callback: (recents: ArrayList<ListItem>) -> Unit) {
        val showHidden = context?.config?.shouldShowHidden() ?: return
        val listItems = arrayListOf<ListItem>()

        val uri = Files.getContentUri("external")
        val projection = arrayOf(
            FileColumns.DATA,
            FileColumns.DISPLAY_NAME,
            FileColumns.DATE_MODIFIED,
            FileColumns.SIZE,
        )

        try {
            val queryArgs = Bundle().apply {
                putInt(ContentResolver.QUERY_ARG_LIMIT, RECENTS_LIMIT)
                putStringArray(ContentResolver.QUERY_ARG_SORT_COLUMNS, arrayOf(FileColumns.DATE_MODIFIED))
                putInt(ContentResolver.QUERY_ARG_SORT_DIRECTION, ContentResolver.QUERY_SORT_DIRECTION_DESCENDING)
            }

            context?.contentResolver?.query(uri, projection, queryArgs, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    do {
                        val path = cursor.getStringValue(FileColumns.DATA)
                        if (File(path).isDirectory) {
                            continue
                        }

                        val name = cursor.getStringValue(FileColumns.DISPLAY_NAME) ?: path.getFilenameFromPath()
                        val size = cursor.getLongValue(FileColumns.SIZE)
                        val modified = cursor.getLongValue(FileColumns.DATE_MODIFIED) * 1000
                        val isHiddenFile = name.startsWith(".")
                        val shouldShow = showHidden || (!isHiddenFile && !path.isPathInHiddenFolder())
                        if (shouldShow && activity?.getDoesFilePathExist(path) == true) {
                            if (wantedMimeTypes.any { isProperMimeType(it, path, false) }) {
                                val fileDirItem = ListItem(path, name, false, 0, size, modified, isSectionTitle = false, isGridTypeDivider = false)
                                listItems.add(fileDirItem)
                            }
                        }
                    } while (cursor.moveToNext())
                }
            }
        } catch (e: Exception) {
            activity?.showErrorToast(e)
        }

        activity?.runOnUiThread {
            callback(listItems)
        }
    }

    private fun getRecyclerAdapter() = recyclerView?.adapter as? ItemsAdapter

    override fun toggleFilenameVisibility() {
        getRecyclerAdapter()?.updateDisplayFilenamesInGrid()
    }

    private fun increaseColumnCount() {
        if (currentViewType == VIEW_TYPE_GRID) {
            context!!.config.fileColumnCnt += 1
            (activity as? MainActivity)?.updateFragmentColumnCounts()
        }
    }

    private fun reduceColumnCount() {
        if (currentViewType == VIEW_TYPE_GRID) {
            context!!.config.fileColumnCnt -= 1
            (activity as? MainActivity)?.updateFragmentColumnCounts()
        }
    }

    override fun columnCountChanged() {
        val rv = recyclerView ?: return
        (rv.layoutManager as? MyGridLayoutManager)?.spanCount = context!!.config.fileColumnCnt
        (activity as? MainActivity)?.refreshMenuItems()
        getRecyclerAdapter()?.apply {
            notifyItemRangeChanged(0, listItems.size)
        }
    }

    override fun setupFontSize() {
        getRecyclerAdapter()?.updateFontSizes()
    }

    override fun setupDateTimeFormat() {
        getRecyclerAdapter()?.updateDateTimeFormat()
    }

    override fun selectedPaths(paths: ArrayList<String>) {
        (activity as MainActivity).pickedPaths(paths)
    }

    override fun deleteFiles(files: ArrayList<FileDirItem>) {
        handleFileDeleting(files, false)
    }

    override fun searchQueryChanged(text: String) {
        lastSearchedText = text
        val normalizedText = text.normalizeString()
        @Suppress("UNCHECKED_CAST")
        val filtered = filesIgnoringSearch.filter {
            it.mName.normalizeString().contains(normalizedText, true)
        }.toMutableList() as ArrayList<ListItem>

        uiState = uiState.copy(
            items = filtered,
            isSwipeRefreshEnabled = lastSearchedText.isEmpty() && activity?.config?.enablePullToRefresh != false,
        )
        getRecyclerAdapter()?.updateItems(filtered, text)
    }

    override fun finishActMode() {
        getRecyclerAdapter()?.finishActMode()
    }
}

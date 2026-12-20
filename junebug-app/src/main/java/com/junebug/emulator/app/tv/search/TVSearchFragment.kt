package com.junebug.emulator.app.tv.search

import android.content.Context
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.leanback.app.SearchSupportFragment
import androidx.leanback.paging.PagingDataAdapter
import androidx.leanback.widget.ArrayObjectAdapter
import androidx.leanback.widget.HeaderItem
import androidx.leanback.widget.ListRow
import androidx.leanback.widget.ListRowPresenter
import androidx.leanback.widget.ObjectAdapter
import androidx.leanback.widget.Presenter
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelProvider
import androidx.paging.LoadState
import com.junebug.emulator.R
import com.junebug.emulator.app.shared.GameInteractor
import com.junebug.emulator.app.tv.shared.GamePresenter
import com.junebug.emulator.common.coroutines.launchOnState
import com.junebug.emulator.lib.library.db.JunebugDatabase
import com.junebug.emulator.lib.library.db.entity.Game
import dagger.android.support.AndroidSupportInjection
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.debounce
import javax.inject.Inject

@OptIn(FlowPreview::class)
class TVSearchFragment : SearchSupportFragment(), SearchSupportFragment.SearchResultProvider {
    @Inject
    lateinit var junebugDb: JunebugDatabase

    @Inject
    lateinit var gameInteractor: GameInteractor

    private val searchDebounce = MutableStateFlow("")

    private lateinit var rowsAdapter: ArrayObjectAdapter
    private lateinit var searchViewModel: TVSearchViewModel
    private var emptyResultsRow: ListRow? = null

    override fun onAttach(context: Context) {
        AndroidSupportInjection.inject(this)
        super.onAttach(context)
    }

    override fun onViewCreated(
        view: View,
        savedInstanceState: Bundle?,
    ) {
        super.onViewCreated(view, savedInstanceState)

        setOnItemViewClickedListener { _, item, _, _ ->
            when (item) {
                is Game -> gameInteractor.onGamePlay(item)
            }
        }

        rowsAdapter = createAdapter()

        val factory = TVSearchViewModel.Factory(junebugDb)
        searchViewModel = ViewModelProvider(this, factory)[TVSearchViewModel::class.java]

        launchOnState(Lifecycle.State.RESUMED) {
            searchViewModel.searchResults
                .collect {
                    val gamesAdapter = (rowsAdapter.get(0) as ListRow).adapter as PagingDataAdapter<Game>
                    gamesAdapter.submitData(lifecycle, it)
                }
        }

        launchOnState(Lifecycle.State.RESUMED) {
            val gamesAdapter = (rowsAdapter.get(0) as ListRow).adapter as PagingDataAdapter<Game>
            gamesAdapter.loadStateFlow.collect { loadStates ->
                emptyResultsRow?.let(rowsAdapter::remove)
                emptyResultsRow = null

                if (
                    searchDebounce.value.isNotBlank() &&
                    loadStates.refresh is LoadState.NotLoading &&
                    gamesAdapter.itemCount == 0
                ) {
                    val emptyAdapter =
                        ArrayObjectAdapter(
                            SearchEmptyPresenter(resources.getString(R.string.search_no_results)),
                        ).apply {
                            add(resources.getString(R.string.search_no_results))
                        }
                    emptyResultsRow =
                        ListRow(
                            HeaderItem(resources.getString(R.string.search_no_results_title)),
                            emptyAdapter,
                        ).also { rowsAdapter.add(it) }
                }
            }
        }

        launchOnState(Lifecycle.State.RESUMED) {
            searchDebounce.debounce(1000)
                .collect { searchViewModel.queryString.value = it }
        }

        setSearchResultProvider(this)
    }

    private fun createAdapter(): ArrayObjectAdapter {
        val searchAdapter = ArrayObjectAdapter(ListRowPresenter())

        val gamePresenter =
            GamePresenter(
                resources.getDimensionPixelSize(com.junebug.emulator.lib.R.dimen.card_size),
                gameInteractor,
            )

        val gamesAdapter = PagingDataAdapter(gamePresenter, Game.DIFF_CALLBACK)
        searchAdapter.add(
            ListRow(
                HeaderItem(resources.getString(R.string.search_all_games)),
                gamesAdapter,
            ),
        )

        return searchAdapter
    }

    override fun getResultsAdapter(): ObjectAdapter {
        return rowsAdapter
    }

    override fun onQueryTextChange(query: String): Boolean {
        searchDebounce.value = query
        return true
    }

    override fun onQueryTextSubmit(query: String): Boolean {
        searchDebounce.value = query
        return true
    }

    @dagger.Module
    class Module
}

private class SearchEmptyPresenter(
    private val emptyMessage: String,
) : Presenter() {
    override fun onCreateViewHolder(parent: ViewGroup): Presenter.ViewHolder {
        val textView =
            TextView(parent.context).apply {
                isFocusable = true
                setPadding(24, 16, 24, 16)
            }
        return Presenter.ViewHolder(textView)
    }

    override fun onBindViewHolder(
        viewHolder: Presenter.ViewHolder,
        item: Any?,
    ) {
        (viewHolder.view as TextView).apply {
            text = emptyMessage
            contentDescription = emptyMessage
        }
    }

    override fun onUnbindViewHolder(viewHolder: Presenter.ViewHolder) = Unit
}

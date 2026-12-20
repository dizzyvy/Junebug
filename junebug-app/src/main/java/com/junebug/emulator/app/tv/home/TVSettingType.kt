package com.junebug.emulator.app.tv.home

import com.junebug.emulator.R

enum class TVSettingType(val icon: Int, val text: Int) {
    INDEXING(R.drawable.ic_refresh_white_64dp, R.string.library_index_notification_title),
    INDEX_FAILED(R.drawable.ic_warning, R.string.library_index_failed_title),
    STOP_RESCAN(R.drawable.ic_stop_white_64dp, R.string.stop),
    RESCAN(R.drawable.ic_refresh_white_64dp, R.string.rescan),
    SHOW_ALL_FAVORITES(R.drawable.ic_more_games, R.string.show_all),
    CHOOSE_DIRECTORY(R.drawable.ic_folder_white_64dp, R.string.directory),
    SETTINGS(R.drawable.ic_settings_white_64dp, R.string.settings),
    SAVE_SYNC(R.drawable.ic_cloud_sync_64dp, R.string.save_sync),
}

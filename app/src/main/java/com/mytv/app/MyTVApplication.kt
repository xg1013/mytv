package com.mytv.app

import android.app.Application
import com.mytv.app.data.db.DatabaseProvider
import com.mytv.app.data.repository.ChannelRepository

class MyTVApplication : Application() {
    val repository: ChannelRepository by lazy {
        ChannelRepository(
            context = this,
            database = DatabaseProvider.getDatabase(this)
        )
    }
}

package com.ogos.apprandomizador.core.data

import com.ogos.apprandomizador.core.model.ItemList

interface IDefaultInitialization {
    suspend fun initializeDatabase(
        needsSeed: Boolean,
        appSettings: IAppSettings,
        repository: IRepository
    )

    fun createDefaultList(): List<ItemList>
}
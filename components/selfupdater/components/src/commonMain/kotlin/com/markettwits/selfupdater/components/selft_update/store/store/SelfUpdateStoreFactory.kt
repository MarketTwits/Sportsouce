package com.markettwits.selfupdater.components.selft_update.store.store

import com.arkivanov.mvikotlin.core.store.SimpleBootstrapper
import com.arkivanov.mvikotlin.core.store.Store
import com.arkivanov.mvikotlin.core.store.StoreFactory
import com.markettwits.selfupdater.api.SelfUpdaterApi
import com.markettwits.version.ApplicationVersion
import com.markettwits.selfupdater.components.notification.model.NewAppVersion
import com.markettwits.selfupdater.components.selft_update.store.store.SelfUpdateStore.*

class SelfUpdateStoreFactory(
    private val storeFactory: StoreFactory,
    private val selfUpdaterApi: SelfUpdaterApi,
    private val installed: ApplicationVersion,
) {

    fun create(newAppVersion: NewAppVersion?): SelfUpdateStore = SelfUpdateStoreImpl(newAppVersion)

    private inner class SelfUpdateStoreImpl(private val newAppVersion: NewAppVersion?) :
        SelfUpdateStore,
        Store<Intent, State, Label> by storeFactory.create(
            name = "SelfUpdateStore",
            initialState = State(
                isLoading = newAppVersion == null,
                newAppInfo = newAppVersion,
                updateTarget = selfUpdaterApi.updateTarget(),
                installSource = installed.installSource,
                installedVersion = listOfNotNull(
                    installed.versionName.takeIf { it.isNotBlank() },
                    installed.versionBuildNumber?.takeIf { it.isNotBlank() }?.let { "($it)" },
                ).joinToString(" "),
            ),
            bootstrapper = SimpleBootstrapper(Unit),
            executorFactory = { SelfUpdateExecutor(selfUpdaterApi) },
            reducer = SelfUpdateReducer
        )
}

package com.markettwits.sportsouce.unauthorized.domain

interface GuestWelcomeRepository {
    /** Selects a photo for a new visit using only local storage. */
    suspend fun cachedContent(): GuestWelcomeContent
    /** Saves validated updates. A screen showing local content can read them after this returns. */
    suspend fun refresh()
}

object LocalGuestWelcomeRepository : GuestWelcomeRepository {
    override suspend fun cachedContent() = GuestWelcomeContent.Local
    override suspend fun refresh() = Unit
}

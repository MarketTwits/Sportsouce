package com.markettwits.core.paging

import androidx.paging.*
import kotlinx.coroutines.CancellationException

private const val INITIAL_LOAD_SIZE = 0

abstract class OffsetAndLimitPagingSourceNew<Value : Any>(
    private val pageSize: Int,
) : PagingSource<Int, Value>() {

    override fun getRefreshKey(state: PagingState<Int, Value>): Int? {
        return null
    }

    override suspend fun load(params: PagingSource.LoadParams<Int>): PagingSource.LoadResult<Int, Value> {
        return try {
            val position = params.key ?: INITIAL_LOAD_SIZE
            val offset = if (params.key != null) {
                position * pageSize
            } else {
                INITIAL_LOAD_SIZE
            }
            val data = load(offset, params.loadSize)
            if (data.isEmpty()) {
                PagingSource.LoadResult.Page<Int, Value>(
                    data = data,
                    prevKey = null,
                    nextKey = null
                )
            } else {
                val nextKey = position + (params.loadSize / pageSize)
                PagingSource.LoadResult.Page(
                    data = data,
                    prevKey = null,
                    nextKey = nextKey
                )
            }

        } catch (exception: CancellationException) {
            throw exception
        } catch (exception: Exception) {
            PagingSource.LoadResult.Error<Int, Value>(
                exception
            )
        }
    }

    abstract suspend fun getTotalCount(): Int

    abstract suspend fun load(offset: Int, limit: Int): List<Value>
}

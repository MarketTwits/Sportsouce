package com.markettwits.sportsouce.start.presentation.result.model

class MemberResultsFilterApi {

    fun createInitialFilterState(members: List<MemberResult>): FilterState {
        val distanceFilters = extractDistancesFromMembers(members).map { filter ->
            DistanceFilter(name = filter, isSelected = false)
        }

        val groupFilters = members
            .map { it.group }
            .filter(String::isNotBlank)
            .distinct()
            .map {
                GroupFilter(name = it, isSelected = false)
            }

        val genderFilters = extractGendersFromMembers(members).map {
            GenderFilter(name = it, isSelected = false)
        }

        return FilterState(
            distanceFilters = distanceFilters,
            groupFilters = groupFilters,
            genderFilters = genderFilters
        )
    }

    fun filterAndSort(
        members: List<MemberResult>,
        filterState: FilterState,
    ): List<MemberResult> {
        val query = filterState.searchQuery.trim()
        val distances = filterState.distanceFilters.filter { it.isSelected }.map { it.name }
        val groups = filterState.groupFilters.filter { it.isSelected }.map { it.name }
        val genders = filterState.genderFilters.filter { it.isSelected }.map { it.name }
        return members.filter { row ->
            (query.isBlank() || row.bodyNumber.trim() == query || row.name.contains(query, ignoreCase = true)) &&
                (distances.isEmpty() || row.distance in distances) &&
                (groups.isEmpty() || row.group in groups) &&
                (genders.isEmpty() || row.sex in genders)
        }.sortedWith(createComparator(filterState.sortBy, filterState.sortOrder))
    }

    private fun createComparator(sortBy: SortBy, sortOrder: SortOrder): Comparator<MemberResult> {
        val comparator = when (sortBy) {
            SortBy.NAME -> compareBy<MemberResult> { it.name }
            SortBy.RESULT -> compareBy<MemberResult> { it.finishSeconds ?: Double.MAX_VALUE }
            SortBy.START_NUMBER -> compareBy<MemberResult> { it.bodyNumber.toIntOrNull() ?: Int.MAX_VALUE }
        }

        return if (sortOrder == SortOrder.ASC) comparator else comparator.reversed()
    }

    fun extractDistancesFromMembers(members: List<MemberResult>): List<String> {
        return members.map { it.distance }.filter(String::isNotBlank).distinct().sorted()
    }

    fun extractGendersFromMembers(members: List<MemberResult>): List<String> {
        return members.map { it.sex }.filter(String::isNotBlank).distinct().sorted()
    }
}
package com.markettwits.sportsouce.start

import com.markettwits.core.time.BaseTimeMapper
import com.markettwits.sportsouce.start.presentation.result.model.MemberResultsFilterApi
import com.markettwits.sportsouce.start.cloud.model.members.StartMemberItem
import com.markettwits.sportsouce.start.cloud.model.result.v1.StartMemberResultRowsV1
import com.markettwits.sportsouce.start.cloud.model.start.*
import com.markettwits.sportsouce.start.data.start.mapper.start.StartRemoteToUiMapperBase
import com.markettwits.sportsouce.start.data.start.mapper.albums.StartAlbumsToUiMapperBase
import com.markettwits.sportsouce.start.data.start.mapper.comments.StartCommentsToUiMapperBase
import com.markettwits.sportsouce.start.data.start.mapper.members.StartMembersToUiMapperBase
import com.markettwits.sportsouce.start.data.start.mapper.result.StartMembersResultsToUiMapperBase
import com.markettwits.sportsouce.start.data.start.mapper.review.StartReviewToUiMapperBase
import com.markettwits.sportsouce.start.data.start.mapper.time.StartTimesMapperBase
import com.markettwits.sportsouce.start.domain.StartItem
import com.markettwits.sportsouce.start.domain.mapper.StartItemToStartsListItemMapper
import com.markettwits.sportsouce.start.domain.mapper.StartsListItemToStartItemMapper
import kotlinx.serialization.json.*
import kotlin.test.*

class StartDateMappingTest {
    private val json = Json { ignoreUnknownKeys = true }
    private val time = BaseTimeMapper()
    private val mapper = StartRemoteToUiMapperBase(time, StartMembersToUiMapperBase(),
        StartMembersResultsToUiMapperBase(), StartCommentsToUiMapperBase(time), StartAlbumsToUiMapperBase(),
        StartTimesMapperBase(time), StartReviewToUiMapperBase())
    private val current = """{
        "id":309,"name":"Юрманка трейл","start_date":"2026-10-17T00:00:00.000Z",
        "end_date":"2026-10-18T10:00:00.000Z","conditionFile":null,"condition_short":null,
        "coordinates":null,"description":null,"sponsors":[],"distances":[],"distinctDistances":{},
        "organizers":[],"payment_disabled":null,"payment_type":null,"posterLinkFile":null,
        "short_name":null,"slug":"yurmanka-trejl-309","start_status":{"code":6,"name":"Старт завершён"},
        "start_time":null,"reg_link":null,"useful_links":[],"results":[]
    }"""
    private val legacyFields = """{
        "city":null,"finish_reg":null,"hashtags":null,"isClosed":null,"kindOfSports":[],"discount":[],
        "reg_on_site":false,"registration_end_date":"2026-10-16T00:00:00Z",
        "registration_start_date":"2026-01-01T00:00:00Z","season":null,"select_kinds_sport":"",
        "serial_number":null,"short_name":"Юрманка трейл","social_networks":[],"start_reg":null,
        "status":null,"viewsCount":1
    }"""

    @Test fun startAttachmentsIgnoreEmptyLinksAndFilesInBothResponses() {
        val links = json.parseToJsonElement("""[
            {"id":219,"start_id":334,"url":"","text":""},
            {"id":220,"start_id":334,"url":"  ","text":"Ссылка"},
            {"id":221,"start_id":334,"url":" https://sportsauce.ru/starts ","text":""}
        ]""")
        val results = json.parseToJsonElement("""[
            {"id":398,"start_id":334,"name":"5 км группы","fileID":14448,"createdAt":"","updatedAt":"",
             "file":{"id":14448,"name":"5.pdf","path":"files","fullPath":"https://example.com/5.pdf"}},
            {"id":399,"start_id":334,"name":"Нет файла","fileID":null,"createdAt":"","updatedAt":"","file":null}
        ]""")
        for (old in listOf(false, true)) {
            val item = map(JsonObject(payload(old) + mapOf("useful_links" to links, "results" to results)), old)
            assertEquals(StartItem.Result(221, "sportsauce.ru", "https://sportsauce.ru/starts"), item.usefulLinks.single())
            assertEquals(StartItem.Result(398, "5 км группы", "https://example.com/5.pdf"), item.result.single())
        }
    }

    @Test fun archiveMetadataIsOptionalAndIndependentFromSeries() {
        val archive = buildJsonObject { put("id", 1); put("name", "Страшно добрый забег"); put("description", "") }
        val series = buildJsonObject { put("id", 3); put("name", "Парковая серия 2026") }
        val item = map(JsonObject(payload(false) + mapOf("archive" to archive, "series" to series)))
        assertEquals(1, item.startArchive?.id)
        assertEquals(3, (item.startSeries as com.markettwits.sportsouce.start.domain.StartItem.StartSeries.Value).id)
        assertNull(map(payload(false)).startArchive)
        assertNull(map(JsonObject(payload(false) + mapOf("archive" to JsonNull))).startArchive)
    }

    @Test fun bothApiVersionsMapDateRangeAndFavoritesRetainIt() {
        for (old in listOf(false, true)) {
            val item = map(payload(old))
            assertEquals("17–18 октября 2026", item.startTime)
            assertEquals("17 октября 2026", item.startData)
            val card = StartItemToStartsListItemMapper.map(item)
            assertEquals(item.startTime, card.displayDate)
            assertEquals(item.startData, card.date)
            val partial = StartsListItemToStartItemMapper.mapToPartialStartItem(card)
            assertEquals(item.id, partial.id)
            // Opening cached cards must preserve the complete range before details arrive.
            assertEquals(card.dateRange, StartItemToStartsListItemMapper.map(partial).dateRange)
        }
    }

    @Test fun missingNullAndInvalidEndDatesDoNotBreakEitherResponseVersion() {
        for (old in listOf(false, true)) for (end in listOf(null, JsonNull, JsonPrimitive(""), JsonPrimitive("invalid"))) {
            val fields = payload(old) - "end_date" + if (end == null) emptyMap() else mapOf("end_date" to end)
            assertEquals("17 октября 2026", map(JsonObject(fields), old).startTime)
        }
    }

    @Test fun ratingsUseTheActualScaleAndKeepDecimalCriterionAverages() {
        val fields = json.parseToJsonElement("""{
            "averageReviewScore":"6.29","reviewsCount":1,"averageLocationScore":"0.00",
            "averageRoadScore":"0.00","averageTeamScore":"0.00",
            "criteria_list":[{"title":"Трасса и разметка","description":"Качество разметки"},{"title":"Площадка старта"}],
            "averageCriteriaScores":[{"title":"Трасса и разметка","averageScore":6},
                {"title":"Площадка старта","averageScore":"5.25"},{"title":"Без оценки","averageScore":null}]
        }""").jsonObject
        val start = map(JsonObject(payload(false) + fields))
        val ratings = assertIs<StartItem.ReviewState.Rated>(start.reviewState).scores
        assertEquals(6.29, ratings.review)
        assertEquals(10, ratings.scale)
        assertEquals(1, ratings.count)
        assertEquals(listOf("Трасса и разметка", "Площадка старта"), ratings.criteria.map { it.title })
        assertEquals(listOf(6.0, 5.25), ratings.criteria.map { it.score })
        assertTrue(start.commentsRemote.postingAvailable)
        assertEquals("Качество разметки", start.commentsRemote.reviewCriteria.first().description)

        val low = map(JsonObject(payload(false) + fields + ("averageReviewScore" to JsonPrimitive("1.29"))))
        assertEquals(1.29, assertIs<StartItem.ReviewState.Rated>(low.reviewState).scores.review)
    }

    @Test fun legacyRatingsKeepFivePointScaleAndOmitMissingScores() {
        val fields = json.parseToJsonElement("""{
            "averageReviewScore":"4.90","reviewsCount":2,"averageLocationScore":"0.00",
            "averageRoadScore":"4.25","averageTeamScore":"5.00","criteria_list":[],"averageCriteriaScores":[]
        }""").jsonObject
        val ratings = assertIs<StartItem.ReviewState.Rated>(map(JsonObject(payload(false) + fields)).reviewState).scores
        assertEquals(4.9, ratings.review)
        assertEquals(5, ratings.scale)
        assertEquals(listOf(4.25, 5.0), ratings.criteria.map { it.score })
        assertEquals(StartItem.ReviewState.NoReviews, map(payload(false)).reviewState)
    }

    @Test fun archivedProtocolAndUnavailableCommentEndpointDoNotEnablePosting() {
        assertFalse(map(payload(true)).commentsRemote.postingAvailable)
        val withoutComments = mapper.map(json.decodeFromJsonElement<StartRemote>(payload(false)),
            emptyList(), emptyList(), emptyList(), null)
        assertFalse(withoutComments.commentsRemote.postingAvailable)
        assertTrue(withoutComments.commentsRemote.rows.isEmpty())
        assertTrue(map(payload(false)).commentsRemote.postingAvailable)
        assertTrue(map(payload(false)).commentsRemote.reviewCriteria.isEmpty())
    }

    private fun payload(old: Boolean) = JsonObject(json.parseToJsonElement(current).jsonObject +
        if (old) json.parseToJsonElement(legacyFields).jsonObject else emptyMap())

    private fun map(fields: JsonObject, old: Boolean = "city" in fields) = mapper.map(
        json.decodeFromJsonElement<StartRemote>(if (old) buildJsonObject { put("start_data", fields) } else fields),
        emptyList(), emptyList(), emptyList(), emptyList())

    @Test fun onlyEnvelopeSelectsLegacyAndPreservesProgramLocationAndEveryParticipant() {
        val fields = JsonObject(payload(true) + buildJsonObject {
            put("slug", "TBZ_2024")
            put("coordinates", "Промышленный парк «Томск»")
            put("city", buildJsonObject { put("id", 1); put("name", "Томск") })
            put("start_archive_id", 1)
            put("start_series_id", 2)
            put("condition_short", "<p>Этапы гонки</p>")
        })
        val remote = json.decodeFromJsonElement<StartRemote>(buildJsonObject { put("start_data", fields) })
        val members = listOf(
            StartMemberItem(1, " Анна ", "Иванова", "1 этап", "Лично", """{"name":"Ж18","sex":"female"}"""),
            StartMemberItem(2, "Иван", "Петров", "1 этап", "Лично", "М18"),
            StartMemberItem(3, "Иван", "Петров", "2 этап", group = "{broken"),
        )
        val item = mapper.map(remote, emptyList(), emptyList(), emptyList(), null, members)
        assertEquals("Томск, Промышленный парк «Томск»", item.startPlace)
        assertEquals("", item.slug)
        assertEquals("<p>Этапы гонки</p>", item.legacy?.summary)
        assertEquals(1, item.startArchive?.id)
        assertEquals(2, assertIs<StartItem.StartSeries.Value>(item.startSeries).id)
        assertEquals(listOf("Ж18", "М18", ""), item.startMembersUi.map { it.group })
        assertNull(map(fields, old = false).legacy)
        val oldFormat = JsonPrimitive("""[[{"value":"Бег","distances":[{"description":"10 км"},{"description":"5 км"}]}]]""")
        val nested = JsonObject(fields + mapOf("condition_short" to JsonNull, "select_kinds_sport" to oldFormat,
            "coordinates" to JsonPrimitive("г. Томск, стадион")))
        assertEquals("10 км, 5 км", map(nested).legacy?.summary)
        assertEquals("г. Томск, стадион", map(nested).startPlace)
        assertEquals("", map(JsonObject(nested + ("select_kinds_sport" to JsonPrimitive("bad")))).legacy?.summary)
    }

    @Test fun partialProtocolRowsPreserveCompleteRowsAndNeverInventATime() {
        val page = json.decodeFromString<StartMemberResultRowsV1>("""{"count":2,"rows":[
            {"id":1,"body_number":null,"distance":null,"group":null,"result":null,"team":null,"sex":null,"circles":"[]"},
            {"id":2,"body_number":"45","result":"00:14:21","distance":"5 км_Ж","circles":"[]"}
        ]}""")
        val rows = mapper.mapR1(page.rows)
        assertEquals(2, rows.size)
        assertTrue(rows.all { it.legacy })
        assertEquals("", rows.first().result)
        assertEquals("00:14:21", rows.last().result)
        assertEquals("5 км", rows.last().distance)
        val filters = MemberResultsFilterApi().createInitialFilterState(rows)
        assertEquals(listOf("5 км"), filters.distanceFilters.map { it.name })
        assertTrue(filters.groupFilters.isEmpty())
        assertEquals(listOf("Ж"), filters.genderFilters.map { it.name })
        val original = page.rows.first()
        val variants = mapper.mapR1(listOf(
            original.copy(distance = "500 _м"),
            original.copy(distance = "500_Ж"),
            original.copy(distance = "6 км_Каникросс"),
        ))
        assertEquals(listOf("500", "500", "6 км_Каникросс"), variants.map { it.distance })
        assertEquals(listOf("М", "Ж", ""), variants.map { it.sex })
    }
}

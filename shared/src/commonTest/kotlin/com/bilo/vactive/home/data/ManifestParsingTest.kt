package com.bilo.vactive.home.data

import com.bilo.vactive.core.network.NetworkJson
import com.bilo.vactive.home.domain.HomeAction
import com.bilo.vactive.home.domain.HomeBlock
import com.bilo.vactive.testing.HomeFixtures
import kotlinx.datetime.LocalTime
import kotlinx.datetime.UtcOffset
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ManifestParsingTest {
    private fun decode(json: String) = NetworkJson.decodeFromString<ManifestResponseDto>(json)

    @Test
    fun `avid runner - 8 blocks decode, experimental is dropped in the domain`() {
        val dto = decode(HomeFixtures.AVID_RUNNER_MANIFEST_JSON)
        assertEquals(8, dto.blocks.size)
        assertIs<ManifestBlockDto.Experimental>(dto.blocks.last())

        val blocks = HomeFixtures.avidRunnerManifest.blocks
        assertEquals(
            listOf(
                HomeBlock.Greeting::class,
                HomeBlock.Hero::class,
                HomeBlock.MyClub::class,
                HomeBlock.ClassCarousel::class,
                HomeBlock.Rewards::class,
                HomeBlock.Goals::class,
                HomeBlock.Promotion::class,
            ),
            blocks.map { it::class },
        )
        val carousel = blocks.filterIsInstance<HomeBlock.ClassCarousel>().single()
        assertEquals(HomeAction.OpenTimetable("club_sea_point"), carousel.viewAll)
        val first = carousel.items.first()
        assertEquals("Booked", first.badge)
        assertEquals(LocalTime(6, 0), first.startsAt?.time)
        assertEquals(UtcOffset(hours = 2), first.startsAt?.offset)
        assertEquals(HomeAction.OpenClass("club_sea_point", "sp-power-spin::2026-05-11"), first.action)
        assertEquals(
            3,
            blocks
                .filterIsInstance<HomeBlock.Goals>()
                .single()
                .items.size,
        )
        assertEquals("Waitlisted", carousel.items[2].badge)
    }

    @Test
    fun `competitive swimmer - 6 blocks, promotion before carousel, bare goal`() {
        val blocks = HomeFixtures.competitiveSwimmerManifest.blocks
        assertEquals(
            listOf(
                HomeBlock.Greeting::class,
                HomeBlock.Hero::class,
                HomeBlock.MyClub::class,
                HomeBlock.Promotion::class,
                HomeBlock.ClassCarousel::class,
                HomeBlock.Goals::class,
            ),
            blocks.map { it::class },
        )
        assertTrue(blocks.none { it is HomeBlock.Rewards })
        val goal =
            blocks
                .filterIsInstance<HomeBlock.Goals>()
                .single()
                .items
                .single()
        assertEquals("goal_get_started", goal.id)
        assertEquals("Set your first goal", goal.title)
        assertNull(goal.subtitle)
        assertNull(goal.imageRef)
        assertNull(goal.action)
    }

    @Test
    fun `unknown block types decode to Unknown and are skipped`() {
        val json =
            """
            {"blocks":[
              {"type":"greeting","title":"Hi"},
              {"type":"liveLeaderboard","entries":[{"name":"x","score":1}]},
              {"title":"no type at all"},
              "not even an object",
              {"type":"hero","title":"Hero"}
            ]}
            """.trimIndent()
        val dto = decode(json)
        assertEquals(5, dto.blocks.size)
        assertEquals("liveLeaderboard", (dto.blocks[1] as ManifestBlockDto.Unknown).type)
        assertNull((dto.blocks[2] as ManifestBlockDto.Unknown).type)
        assertEquals(listOf(HomeBlock.Greeting("Hi"), HomeBlock.Hero("Hero", null)), dto.toDomain().blocks)
    }

    @Test
    fun `a known block missing a required field becomes Unknown instead of failing the manifest`() {
        val dto = decode("""{"blocks":[{"type":"greeting"},{"type":"promotion","title":"Promo"}]}""")
        assertIs<ManifestBlockDto.Unknown>(dto.blocks[0])
        assertEquals(listOf(HomeBlock.Promotion("Promo", null, null)), dto.toDomain().blocks)
    }

    @Test
    fun `unknown action types, bad tiles and bad dates are tolerated`() {
        val json =
            """
            {"blocks":[{"type":"classCarousel","title":"Week",
              "viewAllAction":{"type":"openMap","lat":1},
              "items":[
                {"id":"a","title":"A","startsAt":"tomorrow","actionRef":{"type":"openVideo","url":"x"}},
                {"title":"no id"},
                {"id":"b","title":"B","actionRef":{"type":"openClass","clubId":"c"}},
                {"id":"c","title":"C","badge":"New","futureField":42}
              ]}]}
            """.trimIndent()
        val carousel = decode(json).toDomain().blocks.single() as HomeBlock.ClassCarousel
        assertNull(carousel.viewAll)
        assertEquals(listOf("a", "b", "c"), carousel.items.map { it.id })
        assertNull(carousel.items[0].startsAt)
        assertNull(carousel.items[0].action)
        assertNull(carousel.items[1].action, "openClass without classId is undecodable, so dropped")
        assertEquals("New", carousel.items[2].badge)
    }

    @Test
    fun `missing blocks and an empty manifest decode to nothing`() {
        assertEquals(emptyList(), decode("{}").toDomain().blocks)
        assertEquals(emptyList(), decode("""{"blocks":null}""").toDomain().blocks)
    }
}

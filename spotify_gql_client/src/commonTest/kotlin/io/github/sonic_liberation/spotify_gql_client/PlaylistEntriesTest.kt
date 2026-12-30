/*
 * Changed for SpottyFly, 30 December 2026. Licensed under the GNU Affero General Public License v3 or later.
 */

package io.github.sonic_liberation.spotify_gql_client

import io.github.sonic_liberation.spotify_gql_client.gql.playlist.PlaylistClient
import io.github.sonic_liberation.spotify_gql_client.loader.ResourceLoader
import kotlinx.coroutines.test.runTest
import org.spotube.plugin_interfaces.host_apis.HttpClientAPI
import org.spotube.plugin_interfaces.host_apis.HttpMethod
import org.spotube.plugin_interfaces.host_apis.HttpResponse
import kotlin.test.Test
import kotlin.test.assertEquals

/** Answers each request with the next of [bodies], and remembers what was asked. */
private class Pages(private vararg val bodies: String) : HttpClientAPI {
    val asked = mutableListOf<String>()
    override suspend fun request(
        method: HttpMethod,
        url: String,
        requestHeaders: Map<String, String>?,
        body: String?,
    ): HttpResponse {
        asked += body.orEmpty()
        return HttpResponse(statusCode = 200, headers = emptyMap(), body = bodies[asked.size - 1])
    }
}

class PlaylistEntriesTest {
    private val page = ResourceLoader().readText("fetchPlaylist_200.json")
    private val track = "spotify:track:2Z8WuEywRWYTKe1NybPQEW"
    private val entry = "65366334663265623737346263353761"

    @Test
    fun `finds the entry id of a track, not the track id`() = runTest {
        // The fixture holds 25 of 50 entries, so there is a second page: the same track again, in another entry.
        val client = PlaylistClient(Pages(page, page.replace(entry, "second-page")))

        val found = client.findEntryUids("spotify:playlist:x", setOf(track))

        assertEquals(listOf(entry, "second-page"), found)
    }

    @Test
    fun `finds nothing for a track that isn't there`() = runTest {
        val client = PlaylistClient(Pages(page, page))

        assertEquals(emptyList(), client.findEntryUids("spotify:playlist:x", setOf("spotify:track:absent")))
    }
}

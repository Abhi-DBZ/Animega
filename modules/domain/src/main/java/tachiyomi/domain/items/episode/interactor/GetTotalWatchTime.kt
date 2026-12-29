package tachiyomi.domain.items.episode.interactor

import dev.zacsweers.metro.Inject
import tachiyomi.domain.items.episode.repository.EpisodeRepository

@Inject
class GetTotalWatchTime(
    private val episodeRepository: EpisodeRepository,
) {

    suspend fun await(): Long {
        return episodeRepository.getWatchTimeOfLibrary()
    }
}

package com.acs.oboeruapp.core.i18n

import com.acs.oboeruapp.core.data.local.LanguagePreferencesStore
import kotlin.concurrent.Volatile
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.KSerializer
import kotlinx.serialization.json.Json
import oboeruapp.shared.generated.resources.Res

/**
 * Lazy-loaded, [Mutex]-cached provider of localized learning content overlays.
 * Keeps SQLite seeds, item IDs, SRS states, and Supabase sync completely untouched.
 *
 * When [AppLanguage.ENGLISH] is active, zero overlay JSONs are loaded from disk.
 * When [AppLanguage.INDONESIAN] is selected, overlay assets are decoded once on [Dispatchers.IO]
 * and cached in memory for the process lifetime.
 */
class LocalizedContentStore(
    private val languagePreferencesStore: LanguagePreferencesStore,
    private val resourceReader: suspend (String) -> String = { path ->
        Res.readBytes(path).decodeToString()
    },
) {
    private val json = Json { ignoreUnknownKeys = true }
    private val loadMutex = Mutex()

    @Volatile
    private var cachedIndonesianBundle: ContentLocaleBundle? = null

    val currentBundle: Flow<ContentLocaleBundle> = languagePreferencesStore.language
        .distinctUntilChanged()
        .map { language -> getBundle(language) }

    suspend fun getCurrentBundle(): ContentLocaleBundle =
        getBundle(languagePreferencesStore.getCurrentLanguage())

    suspend fun getBundle(language: AppLanguage): ContentLocaleBundle {
        if (language == AppLanguage.ENGLISH) return ContentLocaleBundle.EMPTY_ENGLISH

        cachedIndonesianBundle?.let { return it }

        return loadMutex.withLock {
            cachedIndonesianBundle?.let { return@withLock it }
            withContext(Dispatchers.IO) {
                val bundle = ContentLocaleBundle(
                    language = AppLanguage.INDONESIAN,
                    kana = loadOverlay(KANA_ID_PATH, KanaLocaleOverlay.serializer()) { KanaLocaleOverlay() },
                    vocab = loadOverlay(N5_VOCAB_ID_PATH, VocabLocaleOverlay.serializer()) { VocabLocaleOverlay() },
                    kanji = loadOverlay(N5_KANJI_ID_PATH, KanjiLocaleOverlay.serializer()) { KanjiLocaleOverlay() },
                    grammar = loadOverlay(N5_GRAMMAR_ID_PATH, GrammarLocaleOverlay.serializer()) { GrammarLocaleOverlay() },
                    reading = loadOverlay(N5_READING_ID_PATH, ReadingLocaleOverlay.serializer()) { ReadingLocaleOverlay() },
                )
                if (bundle.hasAnyContent) {
                    cachedIndonesianBundle = bundle
                }
                bundle
            }
        }
    }

    private suspend fun <T> loadOverlay(
        assetPath: String,
        serializer: KSerializer<T>,
        fallback: () -> T,
    ): T = try {
        val raw = resourceReader(assetPath)
        json.decodeFromString(serializer, raw)
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        fallback()
    }

    companion object {
        const val KANA_ID_PATH: String = "files/i18n/id/kana_id.json"
        const val N5_VOCAB_ID_PATH: String = "files/i18n/id/n5_vocab_id.json"
        const val N5_KANJI_ID_PATH: String = "files/i18n/id/n5_kanji_id.json"
        const val N5_GRAMMAR_ID_PATH: String = "files/i18n/id/n5_grammar_id.json"
        const val N5_READING_ID_PATH: String = "files/i18n/id/n5_reading_id.json"
    }
}

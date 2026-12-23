package com.acs.oboeruapp.core.di

import com.acs.oboeruapp.AppViewModel
import com.acs.oboeruapp.core.data.local.KanaDatabaseSeeder
import com.acs.oboeruapp.core.data.local.LanguagePreferencesStore
import com.acs.oboeruapp.core.data.local.N5GrammarSeeder
import com.acs.oboeruapp.core.data.local.N5KanjiSeeder
import com.acs.oboeruapp.core.data.local.N5ReadingSeeder
import com.acs.oboeruapp.core.data.local.N5VocabSeeder
import com.acs.oboeruapp.core.data.local.ReminderPreferencesStore
import com.acs.oboeruapp.core.data.local.StarterBlockSeedState
import com.acs.oboeruapp.core.data.local.StudyPreferencesStore
import com.acs.oboeruapp.core.data.local.ThemePreferencesStore
import com.acs.oboeruapp.core.data.local.provideOboeruDatabase
import com.acs.oboeruapp.core.data.remote.provideSupabaseClient
import com.acs.oboeruapp.core.data.sync.SupabaseSyncManager
import com.acs.oboeruapp.core.data.sync.SyncManager
import com.acs.oboeruapp.core.data.sync.SyncPreferencesStore
import com.acs.oboeruapp.core.data.sync.SyncScheduler
import com.acs.oboeruapp.core.domain.entitlement.EntitlementProvider
import com.acs.oboeruapp.core.domain.entitlement.OpenBetaEntitlementProvider
import com.acs.oboeruapp.core.domain.time.SystemTimeProvider
import com.acs.oboeruapp.core.domain.time.TimeProvider
import com.acs.oboeruapp.core.i18n.LocalizedContentStore
import com.acs.oboeruapp.core.notification.StudyReminderController
import com.acs.oboeruapp.features.auth.AuthViewModel
import com.acs.oboeruapp.features.auth.data.repository.AuthRepositoryImpl
import com.acs.oboeruapp.features.auth.domain.repository.AuthRepository
import com.acs.oboeruapp.features.deck.DeckManagerViewModel
import com.acs.oboeruapp.features.deck.data.repository.DeckRepositoryImpl
import com.acs.oboeruapp.features.deck.domain.repository.DeckRepository
import com.acs.oboeruapp.features.home.HomeViewModel
import com.acs.oboeruapp.features.jlpt.data.repository.JlptCurriculumRepositoryImpl
import com.acs.oboeruapp.features.jlpt.domain.repository.JlptCurriculumRepository
import com.acs.oboeruapp.features.jlpt.grammar.GrammarUnitDetailViewModel
import com.acs.oboeruapp.features.jlpt.grammar.data.repository.GrammarRepositoryImpl
import com.acs.oboeruapp.features.jlpt.grammar.domain.repository.GrammarRepository
import com.acs.oboeruapp.features.jlpt.grammar.flashcard.GrammarFlashcardViewModel
import com.acs.oboeruapp.features.jlpt.grammar.quiz.GrammarQuizViewModel
import com.acs.oboeruapp.features.jlpt.kanji.KanjiUnitDetailViewModel
import com.acs.oboeruapp.features.jlpt.kanji.data.repository.KanjiRepositoryImpl
import com.acs.oboeruapp.features.jlpt.kanji.domain.repository.KanjiRepository
import com.acs.oboeruapp.features.jlpt.kanji.flashcard.KanjiFlashcardViewModel
import com.acs.oboeruapp.features.jlpt.kanji.quiz.KanjiQuizViewModel
import com.acs.oboeruapp.features.jlpt.matome.MatomeViewModel
import com.acs.oboeruapp.features.jlpt.matome.data.repository.MatomeRepositoryImpl
import com.acs.oboeruapp.features.jlpt.matome.domain.repository.MatomeRepository
import com.acs.oboeruapp.features.jlpt.mocktest.N5MockTestViewModel
import com.acs.oboeruapp.features.jlpt.reading.ReadingPassageViewModel
import com.acs.oboeruapp.features.jlpt.reading.ReadingUnitsViewModel
import com.acs.oboeruapp.features.jlpt.reading.data.repository.ReadingRepositoryImpl
import com.acs.oboeruapp.features.jlpt.reading.domain.repository.ReadingRepository
import com.acs.oboeruapp.features.jlpt.units.JlptModuleUnitsViewModel
import com.acs.oboeruapp.features.jlpt.vocab.VocabUnitDetailViewModel
import com.acs.oboeruapp.features.jlpt.vocab.data.repository.VocabRepositoryImpl
import com.acs.oboeruapp.features.jlpt.vocab.domain.repository.VocabRepository
import com.acs.oboeruapp.features.jlpt.vocab.flashcard.VocabFlashcardViewModel
import com.acs.oboeruapp.features.jlpt.vocab.quiz.VocabQuizViewModel
import com.acs.oboeruapp.features.kana.chart.KanaChartViewModel
import com.acs.oboeruapp.features.kana.data.repository.KanaRepositoryImpl
import com.acs.oboeruapp.features.kana.data.repository.ProgressRepositoryImpl
import com.acs.oboeruapp.features.kana.domain.model.KanaScript
import com.acs.oboeruapp.features.kana.domain.repository.KanaRepository
import com.acs.oboeruapp.features.kana.domain.repository.ProgressRepository
import com.acs.oboeruapp.features.kana.flashcard.KanaFlashcardViewModel
import com.acs.oboeruapp.features.kana.quiz.KanaQuizViewModel
import com.acs.oboeruapp.features.myjapanese.MyJapaneseViewModel
import com.acs.oboeruapp.features.onboarding.data.repository.OnboardingRepositoryImpl
import com.acs.oboeruapp.features.onboarding.domain.repository.OnboardingRepository
import com.acs.oboeruapp.features.profile.ProfileViewModel
import com.acs.oboeruapp.features.review.ReviewViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val repositoryModule = module {
    single<AuthRepository> {
        AuthRepositoryImpl(
            supabase = get(),
            syncManager = get(),
            studyReminderController = get(),
        )
    }
    single<OnboardingRepository> { OnboardingRepositoryImpl(dataStore = get()) }
    single<KanaRepository> {
        KanaRepositoryImpl(
            database = get(),
            seeder = get(),
            localizedContentStore = get(),
        )
    }
    single<JlptCurriculumRepository> {
        JlptCurriculumRepositoryImpl(
            database = get(),
            n5VocabSeeder = get(),
            n5KanjiSeeder = get(),
            n5GrammarSeeder = get(),
            n5ReadingSeeder = get(),
            entitlementProvider = get(),
            timeProvider = get(),
            localizedContentStore = get(),
        )
    }
    single<VocabRepository> {
        VocabRepositoryImpl(
            database = get(),
            seeder = get(),
            localizedContentStore = get(),
        )
    }
    single<KanjiRepository> {
        KanjiRepositoryImpl(
            database = get(),
            seeder = get(),
            localizedContentStore = get(),
        )
    }
    single<GrammarRepository> {
        GrammarRepositoryImpl(
            database = get(),
            seeder = get(),
            localizedContentStore = get(),
        )
    }
    single<ReadingRepository> {
        ReadingRepositoryImpl(
            database = get(),
            seeder = get(),
            localizedContentStore = get(),
        )
    }
    single<MatomeRepository> {
        MatomeRepositoryImpl(
            database = get(),
            timeProvider = get(),
        )
    }
    single<ProgressRepository> {
        ProgressRepositoryImpl(
            database = get(),
            seeder = get(),
            n5VocabSeeder = get(),
            n5KanjiSeeder = get(),
            n5GrammarSeeder = get(),
            timeProvider = get(),
            syncScheduler = get(),
            localizedContentStore = get(),
        )
    }
    single<DeckRepository> {
        DeckRepositoryImpl(
            database = get(),
            progressRepository = get(),
            timeProvider = get(),
            starterBlockSeedState = get(),
            syncScheduler = get(),
        )
    }
}

val viewModelModule = module {
    viewModel {
        AppViewModel(
            authRepository = get(),
            onboardingRepository = get(),
            syncManager = get(),
            themePreferencesStore = get(),
            languagePreferencesStore = get(),
            studyReminderController = get(),
        )
    }
    viewModel {
        AuthViewModel(
            authRepository = get()
        )
    }
    viewModel {
        HomeViewModel(
            authRepository = get(),
            deckRepository = get(),
            jlptCurriculumRepository = get(),
            studyReminderController = get(),
            timeProvider = get(),
        )
    }
    viewModel {
        DeckManagerViewModel(
            deckRepository = get(),
        )
    }
    viewModel { (initialScript: KanaScript) ->
        KanaChartViewModel(
            initialScript = initialScript,
            kanaRepository = get(),
            progressRepository = get(),
        )
    }
    viewModel { params ->
        KanaFlashcardViewModel(
            script = params.get(),
            blockId = params.getOrNull(),
            kanaRepository = get(),
            progressRepository = get(),
            deckRepository = get(),
            timeProvider = get(),
        )
    }
    viewModel { params ->
        KanaQuizViewModel(
            script = params.get(),
            blockId = params.getOrNull(),
            kanaRepository = get(),
            progressRepository = get(),
            deckRepository = get(),
        )
    }
    viewModel { params ->
        ReviewViewModel(
            blockId = params.getOrNull(),
            progressRepository = get(),
            deckRepository = get(),
            studyPreferencesStore = get(),
            timeProvider = get(),
        )
    }
    viewModel {
        MyJapaneseViewModel(
            kanaRepository = get(),
            jlptCurriculumRepository = get(),
            matomeRepository = get(),
            deckRepository = get(),
            progressRepository = get(),
            timeProvider = get(),
        )
    }
    viewModel { params ->
        JlptModuleUnitsViewModel(
            level = params.get(),
            initialModule = params.get(),
            curriculumRepository = get(),
            matomeRepository = get(),
            studyPreferencesStore = get(),
        )
    }
    viewModel { (unitId: String) ->
        VocabUnitDetailViewModel(
            unitId = unitId,
            vocabRepository = get(),
            progressRepository = get(),
            studyPreferencesStore = get(),
        )
    }
    viewModel { (unitId: String) ->
        VocabFlashcardViewModel(
            unitId = unitId,
            vocabRepository = get(),
            progressRepository = get(),
            deckRepository = get(),
            studyPreferencesStore = get(),
            timeProvider = get(),
        )
    }
    viewModel { (unitId: String) ->
        VocabQuizViewModel(
            unitId = unitId,
            vocabRepository = get(),
            progressRepository = get(),
            deckRepository = get(),
            studyPreferencesStore = get(),
        )
    }
    viewModel { (unitId: String) ->
        KanjiUnitDetailViewModel(
            unitId = unitId,
            kanjiRepository = get(),
            progressRepository = get(),
            studyPreferencesStore = get(),
        )
    }
    viewModel { (unitId: String) ->
        KanjiFlashcardViewModel(
            unitId = unitId,
            kanjiRepository = get(),
            progressRepository = get(),
            deckRepository = get(),
            studyPreferencesStore = get(),
            timeProvider = get(),
        )
    }
    viewModel { (unitId: String) ->
        KanjiQuizViewModel(
            unitId = unitId,
            kanjiRepository = get(),
            progressRepository = get(),
            deckRepository = get(),
            studyPreferencesStore = get(),
        )
    }
    viewModel { (unitId: String) ->
        GrammarUnitDetailViewModel(
            unitId = unitId,
            grammarRepository = get(),
            progressRepository = get(),
            studyPreferencesStore = get(),
        )
    }
    viewModel { (unitId: String) ->
        GrammarFlashcardViewModel(
            unitId = unitId,
            grammarRepository = get(),
            progressRepository = get(),
            deckRepository = get(),
            studyPreferencesStore = get(),
            timeProvider = get(),
        )
    }
    viewModel { (unitId: String) ->
        GrammarQuizViewModel(
            unitId = unitId,
            grammarRepository = get(),
            progressRepository = get(),
            deckRepository = get(),
            studyPreferencesStore = get(),
        )
    }
    viewModel { params ->
        ReadingUnitsViewModel(
            level = params.get(),
            curriculumRepository = get(),
            readingRepository = get(),
            studyPreferencesStore = get(),
        )
    }
    viewModel { (passageId: String) ->
        ReadingPassageViewModel(
            passageId = passageId,
            readingRepository = get(),
            curriculumRepository = get(),
            progressRepository = get(),
            deckRepository = get(),
            studyPreferencesStore = get(),
        )
    }
    viewModel { (checkpointId: String) ->
        MatomeViewModel(
            checkpointId = checkpointId,
            vocabRepository = get(),
            kanjiRepository = get(),
            grammarRepository = get(),
            matomeRepository = get(),
            progressRepository = get(),
            deckRepository = get(),
            studyPreferencesStore = get(),
        )
    }
    viewModel {
        N5MockTestViewModel(
            vocabRepository = get(),
            kanjiRepository = get(),
            grammarRepository = get(),
            readingRepository = get(),
            matomeRepository = get(),
            deckRepository = get(),
            studyPreferencesStore = get(),
        )
    }
    viewModel {
        ProfileViewModel(
            authRepository = get(),
            syncManager = get(),
            themePreferencesStore = get(),
            languagePreferencesStore = get(),
            studyReminderController = get(),
            timeProvider = get(),
        )
    }
}

val databaseModule = module {
    single<TimeProvider> { SystemTimeProvider() }
    single { provideOboeruDatabase(driverFactory = get()) }
    single { KanaDatabaseSeeder(database = get()) }
    single { N5VocabSeeder(database = get(), timeProvider = get()) }
    single { N5KanjiSeeder(database = get(), timeProvider = get()) }
    single { N5GrammarSeeder(database = get(), timeProvider = get()) }
    single { N5ReadingSeeder(database = get(), timeProvider = get()) }
    single { StarterBlockSeedState() }
    single { SyncPreferencesStore(dataStore = get()) }
    single { ThemePreferencesStore(dataStore = get()) }
    single { LanguagePreferencesStore(dataStore = get()) }
    single { LocalizedContentStore(languagePreferencesStore = get()) }
    single { StudyPreferencesStore(dataStore = get()) }
    single { ReminderPreferencesStore(dataStore = get()) }
    single {
        StudyReminderController(
            preferencesStore = get(),
            scheduler = get(),
        )
    }
    single<EntitlementProvider> { OpenBetaEntitlementProvider() }
    single<SyncManager> {
        SupabaseSyncManager(
            database = get(),
            supabase = get(),
            preferencesStore = get(),
            starterBlockSeedState = get(),
            timeProvider = get(),
        )
    }
    single<SyncScheduler> { get<SyncManager>() }
}

val networkModule = module {
    single { provideSupabaseClient() }
}

val appModules = listOf(
    platformModule,
    databaseModule,
    repositoryModule,
    viewModelModule,
    networkModule
)


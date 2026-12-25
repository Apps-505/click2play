package com.leclaude.click2play.media.di

import com.leclaude.click2play.core.di.ApplicationScope
import com.leclaude.click2play.core.di.DefaultDispatcher
import com.leclaude.click2play.domain.audio.PreviewPlayer
import com.leclaude.click2play.domain.audio.WaveformExtractor
import com.leclaude.click2play.media.decoder.AudioInspector
import com.leclaude.click2play.media.decoder.PcmDecoder
import com.leclaude.click2play.media.playback.AudioFocusController
import com.leclaude.click2play.media.playback.ExoPlaylistPlayer
import com.leclaude.click2play.media.playback.PlaybackMemory
import com.leclaude.click2play.media.playback.PlaylistPlayer
import com.leclaude.click2play.media.playback.ProgressReporter
import com.leclaude.click2play.media.playback.RemovedWidgetStopper
import com.leclaude.click2play.media.playback.WidgetProgressStore
import com.leclaude.click2play.media.preview.DefaultPreviewPlayer
import com.leclaude.click2play.media.trim.AudioTrimmer
import com.leclaude.click2play.media.waveform.DefaultWaveformExtractor
import org.koin.core.module.dsl.singleOf
import org.koin.core.qualifier.named
import org.koin.dsl.module

/**
 * Décodage, découpage et lecture. [PlaybackMemory], [WidgetProgressStore], [AudioFocusController] et
 * [RemovedWidgetStopper] sont des singletons pour survivre aux instances successives de `PlaybackService` ;
 * [PlaylistPlayer] est propre à chacune de ces instances, [PreviewPlayer] à chaque écran.
 */
val mediaModule =
    module {
        singleOf(::AudioInspector)
        singleOf(::PcmDecoder)
        single { AudioTrimmer(decoder = get(), dispatcher = get(named<DefaultDispatcher>())) }
        single<WaveformExtractor> {
            DefaultWaveformExtractor(decoder = get(), dispatcher = get(named<DefaultDispatcher>()))
        }
        singleOf(::PlaybackMemory)
        singleOf(::WidgetProgressStore)
        single { ProgressReporter(store = get(), refresher = get(), scope = get(named<ApplicationScope>())) }
        singleOf(::AudioFocusController)
        singleOf(::RemovedWidgetStopper)
        factory<PlaylistPlayer> { ExoPlaylistPlayer(context = get()) }
        factory<PreviewPlayer> { DefaultPreviewPlayer(context = get(), memory = get()) }
    }

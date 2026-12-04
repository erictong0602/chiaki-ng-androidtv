package com.chiaking.tv.ui.screens.settings

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.chiaking.tv.R
import com.chiaking.tv.common.settings.Preferences
import com.chiaking.tv.ui.components.settings.*
import com.chiaking.tv.ui.theme.*
@Composable
internal fun SettingsPanelScope.StreamSettingsPanel() {
    val profile = viewModel.streamProfile
    val settings = viewModel.videoSettings
    val autoBitrate = remember(settings.resolution, settings.fps, settings.codec) { settings.preset.bitrate }
    SettingsCard(SurfaceFrosted) {
        TvCycleRow(
            title = stringResource(R.string.stream_profile),
            value = stringResource(
                R.string.stream_profile_value,
                stringResource(if(profile.consoleIsPs5) R.string.ps5 else R.string.ps4),
                stringResource(if(profile.internet) R.string.internet_stream_profile else R.string.local_stream_profile)
            ),
            onNext = viewModel::nextStreamProfile,
            focusRequester = fr(1), onFocus = fb(1)
        )
        TvCycleRow(
            title = stringResource(R.string.resolution),
            value = settings.resolution.title,
            onNext = {
                val next = Preferences.Resolution.entries.let { it[(settings.resolution.ordinal + 1) % it.size] }
                viewModel.updateVideoSettings(settings.copy(resolution = next))
            },
            focusRequester = fr(2), onFocus = fb(2)
        )
        TvCycleRow(
            title = stringResource(R.string.frames_per_second),
            value = settings.fps.title,
            onNext = {
                val next = Preferences.FPS.entries.let { it[(settings.fps.ordinal + 1) % it.size] }
                viewModel.updateVideoSettings(settings.copy(fps = next))
            },
            focusRequester = fr(3), onFocus = fb(3)
        )
        TvCycleRow(
            title = stringResource(R.string.video_codec),
            value = settings.codec.title,
            onNext = {
                if(profile.consoleIsPs5) {
                    val next = Preferences.Codec.entries.let { it[(settings.codec.ordinal + 1) % it.size] }
                    viewModel.updateVideoSettings(settings.copy(codec = next))
                }
            },
            focusRequester = fr(4), onFocus = fb(4)
        )
        TvStepperRow(
            title = stringResource(R.string.bitrate),
            value = settings.bitrate?.let { stringResource(R.string.bitrate_kbps, it) }
                ?: stringResource(R.string.bitrate_auto, autoBitrate),
            summary = stringResource(R.string.bitrate_summary),
            onStep = { steps ->
                val bitrate = ((settings.bitrate ?: autoBitrate) + steps * Preferences.BITRATE_STEP_KBPS)
                    .coerceIn(Preferences.BITRATE_MIN_KBPS, Preferences.BITRATE_MAX_KBPS)
                viewModel.updateVideoSettings(settings.copy(bitrate = bitrate))
            },
            onReset = { viewModel.updateVideoSettings(settings.copy(bitrate = null)) },
            focusRequester = fr(5), onFocus = fb(5)
        )
        TvCycleRow(
            title = stringResource(R.string.display_mode),
            value = stringResource(viewModel.displayMode.titleRes),
            onNext = {
                val values = Preferences.DisplayMode.entries
                viewModel.displayMode = values[(viewModel.displayMode.ordinal + 1) % values.size]
            },
            focusRequester = fr(6), onFocus = fb(6)
        )
        TvSwitchRow(
            stringResource(R.string.idr_on_fec_failure),
            stringResource(R.string.idr_on_fec_failure_summary),
            viewModel.idrOnFec,
            { viewModel.idrOnFec = it },
            focusRequester = fr(7), onFocus = fb(7)
        )
    }
    Spacer(Modifier.height(12.dp))
    Text(stringResource(R.string.internet_stream_profile), style = MaterialTheme.typography.titleMedium)
    SettingsCard(SurfaceFrosted) {
        TvSwitchRow(
            stringResource(R.string.force_nat_port_guessing),
            stringResource(R.string.force_nat_port_guessing_summary),
            viewModel.forceNatPortGuessing,
            { viewModel.forceNatPortGuessing = it },
            focusRequester = fr(8), onFocus = fb(8)
        )
        TvStepperRow(
            title = stringResource(R.string.nat_port_guess_count),
            value = if(viewModel.natPortGuessCount == 0) stringResource(R.string.network_default_count, 75)
                else viewModel.natPortGuessCount.toString(),
            summary = null,
            onStep = {
                val current = viewModel.natPortGuessCount.takeIf { it > 0 } ?: 75
                viewModel.natPortGuessCount = (current + it * 5).coerceIn(1, 75)
            },
            onReset = { viewModel.natPortGuessCount = 0 },
            focusRequester = fr(9), onFocus = fb(9)
        )
        TvStepperRow(
            title = stringResource(R.string.nat_port_guess_socket_count),
            value = if(viewModel.natPortGuessSocketCount == 0) stringResource(R.string.network_default_count, 250)
                else viewModel.natPortGuessSocketCount.toString(),
            summary = null,
            onStep = {
                val current = viewModel.natPortGuessSocketCount.takeIf { it > 0 } ?: 250
                viewModel.natPortGuessSocketCount = (current + it * 25).coerceIn(1, 500)
            },
            onReset = { viewModel.natPortGuessSocketCount = 0 },
            focusRequester = fr(10), onFocus = fb(10)
        )
    }
    Spacer(Modifier.height(12.dp))
    Text(stringResource(R.string.stream_network_settings), style = MaterialTheme.typography.titleMedium)
    SettingsCard(SurfaceFrosted) {
        TvStepperRow(
            title = stringResource(R.string.reported_packet_loss_max),
            value = stringResource(R.string.network_percent, viewModel.reportedPacketLossMaxPercent),
            summary = stringResource(R.string.reported_packet_loss_max_summary),
            onStep = { viewModel.reportedPacketLossMaxPercent = (viewModel.reportedPacketLossMaxPercent + it).coerceIn(0, 100) },
            onReset = { viewModel.reportedPacketLossMaxPercent = 5 },
            focusRequester = fr(11), onFocus = fb(11)
        )
        TvStepperRow(
            title = stringResource(R.string.packet_loss_warning),
            value = if(viewModel.packetLossWarningPercent == 0) stringResource(R.string.network_warning_off)
                else stringResource(R.string.network_percent, viewModel.packetLossWarningPercent),
            summary = stringResource(R.string.packet_loss_warning_summary),
            onStep = { viewModel.packetLossWarningPercent = (viewModel.packetLossWarningPercent + it).coerceIn(0, 100) },
            onReset = { viewModel.packetLossWarningPercent = 3 },
            focusRequester = fr(12), onFocus = fb(12)
        )
    }
}

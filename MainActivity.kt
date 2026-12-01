package com.drazad.modmusik

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import kotlinx.coroutines.delay
import java.util.Locale

private val Background = Color(0xFF070B10)
private val Panel = Color(0xFF101923)
private val Neon = Color(0xFF00F5B8)
private val Purple = Color(0xFFB56CFF)
private val Muted = Color(0xFF8A9AA8)

data class Track(val uri: Uri, val name: String)

class MainActivity : ComponentActivity() {
    private var player: ExoPlayer? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        player = ExoPlayer.Builder(this).build()
        setContent { ModMusikApp(player!!) }
    }

    override fun onDestroy() {
        player?.release()
        player = null
        super.onDestroy()
    }
}

@Composable
fun ModMusikApp(player: ExoPlayer) {
    var tracks by remember { mutableStateOf(listOf<Track>()) }
    var selected by remember { mutableIntStateOf(-1) }
    var playing by remember { mutableStateOf(false) }
    var position by remember { mutableLongStateOf(0L) }
    var duration by remember { mutableLongStateOf(0L) }
    var query by remember { mutableStateOf("") }

    val picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        val added = uris.map { uri ->
            runCatching {
                // Keep access to files selected by the user.
                uri.let { }
                val name = uri.lastPathSegment?.substringAfterLast('/') ?: "Audio track"
                Track(uri, name.substringAfterLast(':').ifBlank { "Audio track" })
            }.getOrNull()
        }.filterNotNull()
        tracks = (tracks + added).distinctBy { it.uri }
        added.firstOrNull()?.let { track ->
            selected = tracks.indexOf(track)
            player.setMediaItem(MediaItem.fromUri(track.uri))
            player.prepare()
            player.play()
            playing = true
        }
    }

    LaunchedEffect(player) {
        while (true) {
            playing = player.isPlaying
            position = player.currentPosition.coerceAtLeast(0)
            duration = player.duration.takeIf { it > 0 } ?: 0
            delay(500)
        }
    }

    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) { playing = isPlaying }
            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_ENDED) {
                    if (selected + 1 < tracks.size) playTrack(selected + 1, tracks, player) { selected = it }
                }
            }
        }
        player.addListener(listener)
        onDispose { player.removeListener(listener) }
    }

    val current = tracks.getOrNull(selected)
    val filtered = tracks.withIndex().filter {
        it.value.name.contains(query, ignoreCase = true)
    }

    MaterialTheme(colorScheme = darkColorScheme(
        background = Background, surface = Panel, primary = Neon,
        secondary = Purple, onBackground = Color.White, onSurface = Color.White
    )) {
        Column(
            Modifier.fillMaxSize().background(Background)
        ) {
            Header()
            Column(Modifier.weight(1f).padding(horizontal = 16.dp)) {
                Spacer(Modifier.height(14.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("YOUR SOUNDSPACE", color = Muted, fontSize = 10.sp, letterSpacing = 2.sp)
                        Text("Music, reimagined.", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                    }
                    StatusPill()
                }
                Spacer(Modifier.height(14.dp))
                PlayerCard(
                    title = current?.name ?: "No track selected",
                    playing = playing,
                    position = position,
                    duration = duration,
                    onPlay = {
                        if (player.mediaItemCount == 0 && tracks.isNotEmpty()) {
                            playTrack(0, tracks, player) { selected = it }
                        } else if (playing) player.pause() else player.play()
                    },
                    onPrevious = {
                        if (selected > 0) playTrack(selected - 1, tracks, player) { selected = it }
                    },
                    onNext = {
                        if (selected + 1 < tracks.size) playTrack(selected + 1, tracks, player) { selected = it }
                    },
                    onSeek = { player.seekTo(it) }
                )
                Spacer(Modifier.height(16.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("PLAYLIST", color = Neon, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                    Spacer(Modifier.weight(1f))
                    Text("${tracks.size} TRACKS", color = Muted, fontSize = 10.sp)
                }
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = query, onValueChange = { query = it },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("Search your music", color = Muted) },
                    leadingIcon = { Icon(Icons.Default.Search, null, tint = Neon) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Neon, unfocusedBorderColor = Color(0xFF263744),
                        focusedTextColor = Color.White, unfocusedTextColor = Color.White,
                        cursorColor = Neon
                    )
                )
                Spacer(Modifier.height(8.dp))
                if (filtered.isEmpty()) {
                    EmptyState()
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        itemsIndexed(filtered) { _, item ->
                            TrackRow(
                                number = item.index + 1,
                                track = item.value,
                                active = item.index == selected,
                                onClick = {
                                    playTrack(item.index, tracks, player) { selected = it }
                                }
                            )
                        }
                    }
                }
            }
            BottomBar(onAdd = {
                picker.launch(arrayOf("audio/*"))
            })
        }
    }
}

private fun playTrack(index: Int, tracks: List<Track>, player: ExoPlayer, update: (Int) -> Unit) {
    val track = tracks.getOrNull(index) ?: return
    update(index)
    player.setMediaItem(MediaItem.fromUri(track.uri))
    player.prepare()
    player.play()
}

@Composable
private fun Header() {
    Row(
        Modifier.fillMaxWidth().background(Color(0xFF0B141D)).padding(horizontal = 18.dp, vertical = 17.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(38.dp).clip(RoundedCornerShape(12.dp)).background(Neon.copy(alpha = .12f)), contentAlignment = Alignment.Center) {
            Icon(Icons.Default.GraphicEq, null, tint = Neon)
        }
        Spacer(Modifier.width(11.dp))
        Column(Modifier.weight(1f)) {
            Text("MOD MUSIK", color = Color.White, fontWeight = FontWeight.Black, letterSpacing = 2.sp)
            Text("CYBER AUDIO EXPERIENCE", color = Neon, fontSize = 9.sp, letterSpacing = 1.5.sp)
        }
        Text("● LIVE", color = Neon, fontSize = 10.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun StatusPill() {
    Row(
        Modifier.clip(CircleShape).background(Neon.copy(alpha = .1f)).border(1.dp, Neon.copy(alpha = .35f), CircleShape).padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(6.dp).clip(CircleShape).background(Neon))
        Spacer(Modifier.width(6.dp))
        Text("READY", color = Neon, fontSize = 9.sp, letterSpacing = 1.sp)
    }
}

@Composable
private fun PlayerCard(
    title: String, playing: Boolean, position: Long, duration: Long,
    onPlay: () -> Unit, onPrevious: () -> Unit, onNext: () -> Unit, onSeek: (Long) -> Unit
) {
    val infinite = rememberInfiniteTransition(label = "pulse")
    val pulse by infinite.animateFloat(
        initialValue = .35f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1100), RepeatMode.Reverse), label = "glow"
    )
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp))
            .background(Brush.linearGradient(listOf(Color(0xFF142632), Color(0xFF171327), Color(0xFF101923))))
            .border(1.dp, Neon.copy(alpha = .35f), RoundedCornerShape(22.dp)).padding(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(86.dp).clip(RoundedCornerShape(18.dp))
                    .background(Brush.linearGradient(listOf(Neon.copy(alpha = .25f), Purple.copy(alpha = .3f)))),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.Album, null, tint = Neon, modifier = Modifier.size(48.dp))
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text("NOW PLAYING", color = Neon, fontSize = 9.sp, letterSpacing = 2.sp)
                Spacer(Modifier.height(5.dp))
                Text(title, color = Color.White, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(if (playing) "PLAYING • LOCAL AUDIO" else "YOUR MUSIC LIBRARY", color = Muted, fontSize = 9.sp)
            }
        }
        Spacer(Modifier.height(14.dp))
        Canvas(Modifier.fillMaxWidth().height(35.dp)) {
            val bars = 48
            val gap = 4.dp.toPx()
            val barWidth = (size.width - gap * (bars - 1)) / bars
            for (i in 0 until bars) {
                val h = (0.18f + ((i * 17 % 23) / 30f)) * size.height * (if (playing) pulse else .35f)
                drawRoundRect(
                    brush = Brush.verticalGradient(listOf(Neon, Purple)),
                    topLeft = androidx.compose.ui.geometry.Offset(i * (barWidth + gap), (size.height - h) / 2),
                    size = androidx.compose.ui.geometry.Size(barWidth, h),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(4f)
                )
            }
        }
        Slider(
            value = if (duration > 0) position.toFloat().coerceIn(0f, duration.toFloat()) else 0f,
            onValueChange = { onSeek(it.toLong()) },
            valueRange = 0f..(duration.coerceAtLeast(1).toFloat()),
            colors = SliderDefaults.colors(thumbColor = Neon, activeTrackColor = Neon, inactiveTrackColor = Color(0xFF34434E))
        )
        Row {
            Text(timeText(position), color = Muted, fontSize = 10.sp)
            Spacer(Modifier.weight(1f))
            Text(timeText(duration), color = Muted, fontSize = 10.sp)
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onPrevious) { Icon(Icons.Default.SkipPrevious, null, tint = Color.White) }
            IconButton(
                onClick = onPlay,
                modifier = Modifier.size(54.dp).clip(CircleShape).background(Neon.copy(alpha = .16f)).border(1.dp, Neon, CircleShape)
            ) {
                Icon(if (playing) Icons.Default.Pause else Icons.Default.PlayArrow, null, tint = Neon, modifier = Modifier.size(30.dp))
            }
            IconButton(onClick = onNext) { Icon(Icons.Default.SkipNext, null, tint = Color.White) }
        }
    }
}

private fun timeText(ms: Long): String {
    val seconds = (ms / 1000).coerceAtLeast(0)
    return String.format(Locale.getDefault(), "%d:%02d", seconds / 60, seconds % 60)
}

@Composable
private fun TrackRow(number: Int, track: Track, active: Boolean, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(13.dp))
            .background(if (active) Neon.copy(alpha = .1f) else Panel)
            .border(1.dp, if (active) Neon.copy(alpha = .5f) else Color(0xFF1B2934), RoundedCornerShape(13.dp))
            .clickable(onClick = onClick).padding(11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(number.toString().padStart(2, '0'), color = if (active) Neon else Muted, fontSize = 11.sp)
        Spacer(Modifier.width(12.dp))
        Icon(Icons.Default.MusicNote, null, tint = if (active) Neon else Purple)
        Spacer(Modifier.width(10.dp))
        Text(track.name, color = Color.White, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis, fontSize = 12.sp)
        if (active) Icon(Icons.Default.GraphicEq, null, tint = Neon)
    }
}

@Composable
private fun EmptyState() {
    Column(
        Modifier.fillMaxWidth().padding(vertical = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(Icons.Default.LibraryMusic, null, tint = Purple, modifier = Modifier.size(38.dp))
        Spacer(Modifier.height(8.dp))
        Text("YOUR SOUNDSPACE IS EMPTY", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        Text("Tap + ADD MUSIC to import audio from your phone.", color = Muted, fontSize = 10.sp)
    }
}

@Composable
private fun BottomBar(onAdd: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().background(Color(0xFF0B141D)).padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text("MOD MUSIK", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
            Text("SOUND WITHOUT LIMITS", color = Muted, fontSize = 8.sp, letterSpacing = 1.sp)
        }
        Button(
            onClick = onAdd,
            colors = ButtonDefaults.buttonColors(containerColor = Neon, contentColor = Background),
            shape = RoundedCornerShape(12.dp)
        ) {
            Icon(Icons.Default.Add, null)
            Spacer(Modifier.width(4.dp))
            Text("ADD MUSIC", fontWeight = FontWeight.Bold, fontSize = 11.sp)
        }
    }
}

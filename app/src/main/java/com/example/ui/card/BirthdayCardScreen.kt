package com.example.ui.card

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Flip
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.ui.theme.CyanLiquidity
import com.example.ui.theme.EmeraldBullish
import com.example.ui.theme.GoldDeep
import com.example.ui.theme.GoldLight
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceElevated
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.PlayfairDisplayFontFamily
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.io.File
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun BirthdayCardScreen(
    sunnyPhotoPath: String?,
    cardConfig: BirthdayCardConfig,
    soundAndHapticsEnabled: Boolean,
    onPhotoSelected: (android.net.Uri) -> Unit,
    onUpdateCardConfig: (BirthdayCardConfig) -> Unit,
    onToggleSoundAndHaptics: () -> Unit,
    onCardFlipFeedback: () -> Unit,
    onCardTiltTickFeedback: () -> Unit,
    onCardSavedFeedback: () -> Unit,
    onUnlockTerminal: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val density = LocalDensity.current.density

    var isFlipped by remember { mutableStateOf(false) }
    var isGyroOrbitDemo by remember { mutableStateOf(true) }
    var showQrStudioSheet by remember { mutableStateOf(false) }
    var dragTiltX by remember { mutableFloatStateOf(0f) }
    var dragTiltY by remember { mutableFloatStateOf(0f) }
    var lastDetentBucket by remember { mutableStateOf(0) }
    var sensorTiltX by remember { mutableFloatStateOf(0f) }
    var sensorTiltY by remember { mutableFloatStateOf(0f) }
    var gyroActiveLabel by remember { mutableStateOf("GYRO 3D") }

    val cardQrBitmap = remember(cardConfig.effectiveQrPayload) {
        BirthdayCardQrExporter.generateQrBitmap(
            content = cardConfig.effectiveQrPayload,
            sizePx = 220
        )
    }

    // True Gyroscope + Rotation Vector + Gravity fusion (zero permissions required)
    DisposableEffect(context) {
        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val gyroSensor = sensorManager?.getDefaultSensor(Sensor.TYPE_GYROSCOPE)
        val rotationSensor = sensorManager?.getDefaultSensor(Sensor.TYPE_GAME_ROTATION_VECTOR)
            ?: sensorManager?.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
        val gravitySensor = sensorManager?.getDefaultSensor(Sensor.TYPE_GRAVITY)
            ?: sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

        var lastGyroTimestamp = 0L
        var gyroAccumX = 0f
        var gyroAccumY = 0f
        val rotMatrix = FloatArray(9)
        val orientation = FloatArray(3)

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                when (event.sensor.type) {
                    Sensor.TYPE_GYROSCOPE -> {
                        if (lastGyroTimestamp != 0L) {
                            val dt = ((event.timestamp - lastGyroTimestamp) * 1e-9f).coerceIn(0f, 0.1f)
                            // Integrate angular velocity with gentle spring decay back to neutral
                            gyroAccumX = (gyroAccumX + Math.toDegrees((event.values[0] * dt).toDouble()).toFloat() * 1.6f) * 0.96f
                            gyroAccumY = (gyroAccumY + Math.toDegrees((event.values[1] * dt).toDouble()).toFloat() * 1.8f) * 0.96f
                            sensorTiltX = gyroAccumX.coerceIn(-20f, 20f)
                            sensorTiltY = gyroAccumY.coerceIn(-24f, 24f)
                            if (abs(event.values[0]) > 0.08f || abs(event.values[1]) > 0.08f) {
                                gyroActiveLabel = "GYRO LIVE"
                            }
                        }
                        lastGyroTimestamp = event.timestamp
                    }
                    Sensor.TYPE_GAME_ROTATION_VECTOR, Sensor.TYPE_ROTATION_VECTOR -> {
                        SensorManager.getRotationMatrixFromVector(rotMatrix, event.values)
                        SensorManager.getOrientation(rotMatrix, orientation)
                        val pitchDeg = Math.toDegrees(orientation[1].toDouble()).toFloat()
                        val rollDeg = Math.toDegrees(orientation[2].toDouble()).toFloat()
                        sensorTiltX = sensorTiltX * 0.80f + ((pitchDeg + 35f) * 0.45f).coerceIn(-18f, 18f) * 0.20f
                        sensorTiltY = sensorTiltY * 0.80f + (rollDeg * 0.55f).coerceIn(-22f, 22f) * 0.20f
                        gyroActiveLabel = "3D IMU LIVE"
                    }
                    Sensor.TYPE_GRAVITY, Sensor.TYPE_ACCELEROMETER -> {
                        val gx = (event.values[0] / 9.81f).coerceIn(-1f, 1f)
                        val gy = ((event.values[1] - 5f) / 9.81f).coerceIn(-1f, 1f)
                        sensorTiltY = sensorTiltY * 0.84f + (-gx * 14f) * 0.16f
                        sensorTiltX = sensorTiltX * 0.84f + (gy * 11f) * 0.16f
                    }
                }
            }
            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }

        when {
            gyroSensor != null -> {
                sensorManager?.registerListener(listener, gyroSensor, SensorManager.SENSOR_DELAY_GAME)
                if (gravitySensor != null) {
                    sensorManager?.registerListener(listener, gravitySensor, SensorManager.SENSOR_DELAY_UI)
                }
            }
            rotationSensor != null -> {
                sensorManager?.registerListener(listener, rotationSensor, SensorManager.SENSOR_DELAY_GAME)
            }
            gravitySensor != null -> {
                sensorManager?.registerListener(listener, gravitySensor, SensorManager.SENSOR_DELAY_UI)
            }
        }
        onDispose {
            sensorManager?.unregisterListener(listener)
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onPhotoSelected(uri)
        }
    }

    val flipRotation by animateFloatAsState(
        targetValue = if (isFlipped) 180f else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "card_flip"
    )

    val infiniteTransition = rememberInfiniteTransition(label = "card_ambient")
    val shimmerPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmer_phase"
    )
    val orbitWave by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 6400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "orbit_wave"
    )
    val floatBob by infiniteTransition.animateFloat(
        initialValue = -6f,
        targetValue = 6f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "float_bob"
    )

    val demoTiltX = if (isGyroOrbitDemo && abs(dragTiltX) < 0.5f) sin(orbitWave) * 7.5f else 0f
    val demoTiltY = if (isGyroOrbitDemo && abs(dragTiltY) < 0.5f) cos(orbitWave) * 11.5f else 0f

    val animatedTiltX by animateFloatAsState(
        targetValue = (dragTiltX + sensorTiltX + demoTiltX).coerceIn(-22f, 22f),
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "tilt_x"
    )
    val animatedTiltY by animateFloatAsState(
        targetValue = (dragTiltY + sensorTiltY + demoTiltY).coerceIn(-28f, 28f),
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "tilt_y"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianVoid)
    ) {
        // Atmospheric obsidian & gold luxury backdrop
        Image(
            painter = painterResource(id = R.drawable.img_card_space_bg_1797083424509),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            alpha = 0.88f,
            modifier = Modifier.fillMaxSize()
        )

        // Floating gold & holographic stardust particles reacting to tilt parallax
        Canvas(modifier = Modifier.fillMaxSize()) {
            for (i in 0 until 32) {
                val angle = (i * 47.3 + shimmerPhase * 360.0) * (PI / 180.0)
                val depth = 0.6f + (i % 4) * 0.35f
                val x = (((i * 137.5f) % size.width) + (cos(angle) * 14f).toFloat() - animatedTiltY * 1.4f * depth)
                    .coerceIn(0f, size.width)
                val y = (((i * 89.3f + shimmerPhase * 120f) % size.height) + animatedTiltX * 1.1f * depth)
                    .coerceIn(0f, size.height)
                val radius = if (i % 4 == 0) 3.4f else 1.8f
                val alpha = (0.18f + 0.38f * abs(sin(angle)).toFloat())
                drawCircle(
                    color = when {
                        i % 6 == 0 -> CyanLiquidity.copy(alpha = alpha * 0.7f)
                        i % 5 == 0 -> EmeraldBullish.copy(alpha = alpha * 0.7f)
                        else -> GoldPrimary.copy(alpha = alpha)
                    },
                    radius = radius,
                    center = Offset(x, y)
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top VIP Header + Live Gyroscope Telemetry Pill
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = ObsidianSurface.copy(alpha = 0.82f),
                    border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.5f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = GoldPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "${cardConfig.birthdayDate.uppercase()} • VIP EDITION",
                            style = MaterialTheme.typography.labelMedium,
                            color = GoldLight,
                            letterSpacing = 1.4.sp
                        )
                    }
                }

                // Live 3D Gyroscope Pitch / Roll HUD + Sound & Haptics Toggle
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        onClick = { isGyroOrbitDemo = !isGyroOrbitDemo },
                        shape = RoundedCornerShape(50),
                        color = ObsidianSurfaceElevated.copy(alpha = 0.72f),
                        border = BorderStroke(
                            1.dp,
                            if (isGyroOrbitDemo) CyanLiquidity.copy(alpha = 0.5f) else GoldPrimary.copy(alpha = 0.3f)
                        ),
                        modifier = Modifier.testTag("gyro_orbit_toggle")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ScreenRotation,
                                contentDescription = "Toggle 3D Gyroscope Orbit",
                                tint = CyanLiquidity,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "$gyroActiveLabel • P:${"%+.1f".format(animatedTiltX)}° R:${"%+.1f".format(animatedTiltY)}°",
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 10.sp,
                                color = TextSecondary
                            )
                        }
                    }

                    Surface(
                        onClick = onToggleSoundAndHaptics,
                        shape = RoundedCornerShape(50),
                        color = ObsidianSurfaceElevated.copy(alpha = 0.72f),
                        border = BorderStroke(
                            1.dp,
                            if (soundAndHapticsEnabled) EmeraldBullish.copy(alpha = 0.55f) else TextMuted.copy(alpha = 0.4f)
                        ),
                        modifier = Modifier.testTag("card_sfx_haptics_toggle")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = if (soundAndHapticsEnabled) Icons.Rounded.VolumeUp else Icons.Rounded.VolumeOff,
                                contentDescription = if (soundAndHapticsEnabled) "Mute Sound and Haptics" else "Enable Sound and Haptics",
                                tint = if (soundAndHapticsEnabled) EmeraldBullish else TextMuted,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = if (soundAndHapticsEnabled) "SFX" else "MUTE",
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 10.sp,
                                color = if (soundAndHapticsEnabled) EmeraldBullish else TextMuted
                            )
                        }
                    }
                }
            }

            // Center 3D Holographic Interactive Card with Multi-Layer Parallax
            val totalYRotation = flipRotation + animatedTiltY
            val normY = ((totalYRotation % 360f) + 360f) % 360f
            val showingBack = normY in 90f..270f

            Box(
                modifier = Modifier
                    .widthIn(max = 420.dp)
                    .fillMaxWidth()
                    .aspectRatio(0.67f)
                    .graphicsLayer {
                        translationY = floatBob * density
                        rotationX = animatedTiltX
                        rotationY = totalYRotation
                        cameraDistance = 13f * density
                        shadowElevation = 24f * density
                    }
                    .pointerInput(Unit) {
                        detectDragGestures(
                            onDragEnd = {
                                if (abs(dragTiltY) > 28f) {
                                    isFlipped = !isFlipped
                                    onCardFlipFeedback()
                                }
                                dragTiltX = 0f
                                dragTiltY = 0f
                                lastDetentBucket = 0
                            },
                            onDragCancel = {
                                dragTiltX = 0f
                                dragTiltY = 0f
                                lastDetentBucket = 0
                            },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                dragTiltY = (dragTiltY + dragAmount.x * 0.25f).coerceIn(-55f, 55f)
                                dragTiltX = (dragTiltX - dragAmount.y * 0.18f).coerceIn(-26f, 26f)
                                val bucket = (dragTiltY / 12f).toInt()
                                if (bucket != lastDetentBucket) {
                                    lastDetentBucket = bucket
                                    onCardTiltTickFeedback()
                                }
                            }
                        )
                    }
                    .clickable(onClickLabel = stringResource(R.string.cd_flip_card)) {
                        isFlipped = !isFlipped
                        onCardFlipFeedback()
                    }
                    .testTag("birthday_3d_card"),
                contentAlignment = Alignment.Center
            ) {
                if (!showingBack) {
                    BirthdayCardFront(
                        sunnyPhotoPath = sunnyPhotoPath,
                        cardConfig = cardConfig,
                        qrBitmap = cardQrBitmap,
                        shimmerPhase = shimmerPhase,
                        tiltX = animatedTiltX,
                        tiltY = animatedTiltY,
                        onUploadPhotoClick = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        onOpenQrStudio = { showQrStudioSheet = true }
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer { rotationY = 180f }
                    ) {
                        BirthdayCardBack(
                            cardConfig = cardConfig,
                            shimmerPhase = shimmerPhase,
                            tiltX = animatedTiltX,
                            tiltY = animatedTiltY,
                            onUnlockTerminal = onUnlockTerminal
                        )
                    }
                }
            }

            // Bottom Interactive Action Bar
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        onClick = {
                            isFlipped = !isFlipped
                            onCardFlipFeedback()
                        },
                        shape = RoundedCornerShape(14.dp),
                        color = ObsidianSurfaceElevated.copy(alpha = 0.9f),
                        border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("flip_card_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Flip,
                                contentDescription = stringResource(R.string.cd_flip_card),
                                tint = GoldPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = if (isFlipped) "Front" else "Flip",
                                style = MaterialTheme.typography.labelLarge,
                                color = TextPrimary
                            )
                        }
                    }

                    Surface(
                        onClick = { showQrStudioSheet = true },
                        shape = RoundedCornerShape(14.dp),
                        color = ObsidianSurfaceElevated.copy(alpha = 0.9f),
                        border = BorderStroke(1.dp, CyanLiquidity.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("open_qr_studio_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.QrCode2,
                                contentDescription = "Customize Digital Card & App QR Code",
                                tint = CyanLiquidity,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Card & QR",
                                style = MaterialTheme.typography.labelLarge,
                                color = TextPrimary
                            )
                        }
                    }

                    if (!isFlipped) {
                        Button(
                            onClick = onUnlockTerminal,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = GoldPrimary,
                                contentColor = ObsidianVoid
                            ),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("quick_unlock_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LockOpen,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Unlock",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                Text(
                    text = "Tilt phone for 3D hologram • Tap QR to scan, save PNG or share",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted
                )
            }
        }

        if (showQrStudioSheet) {
            BirthdayCardQrStudioSheet(
                config = cardConfig,
                sunnyPhotoPath = sunnyPhotoPath,
                onUpdateConfig = onUpdateCardConfig,
                onExportSuccessFeedback = onCardSavedFeedback,
                onDismiss = { showQrStudioSheet = false }
            )
        }
    }
}

@Composable
private fun BirthdayCardFront(
    sunnyPhotoPath: String?,
    cardConfig: BirthdayCardConfig,
    qrBitmap: android.graphics.Bitmap?,
    shimmerPhase: Float,
    tiltX: Float,
    tiltY: Float,
    onUploadPhotoClick: () -> Unit,
    onOpenQrStudio: () -> Unit
) {
    val cardShape = RoundedCornerShape(26.dp)
    val holoShift = (tiltY / 28f).coerceIn(-1f, 1f)
    val foilBrush = Brush.linearGradient(
        colors = listOf(
            GoldDeep,
            GoldPrimary,
            GoldLight,
            CyanLiquidity.copy(alpha = 0.85f),
            GoldPrimary,
            GoldDeep
        ),
        start = Offset(0f, 0f),
        end = Offset(700f + holoShift * 260f, 950f)
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .clip(cardShape)
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        Color(0xFF151A28),
                        Color(0xFF0A0C13),
                        Color(0xFF17130B),
                        Color(0xFF090D16)
                    )
                )
            )
            .border(2.dp, foilBrush, cardShape)
    ) {
        // Multi-band prismatic holographic diffraction layer + guilloché concentric rings
        Canvas(modifier = Modifier.fillMaxSize()) {
            val sheenCenterX = size.width * (0.5f + holoShift * 0.48f) +
                (sin(shimmerPhase * 2f * PI).toFloat() * size.width * 0.16f)
            val sheenCenterY = size.height * (0.5f - (tiltX / 22f) * 0.35f)

            // Prismatic iridescent foil sweep reacting directly to gyroscope/drag tilt
            drawRect(
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.Transparent,
                        GoldLight.copy(alpha = 0.13f),
                        Color(0xFF8B5CF6).copy(alpha = 0.09f),
                        CyanLiquidity.copy(alpha = 0.12f),
                        EmeraldBullish.copy(alpha = 0.11f),
                        GoldPrimary.copy(alpha = 0.12f),
                        Color.Transparent
                    ),
                    start = Offset(sheenCenterX - size.width * 0.65f, 0f),
                    end = Offset(sheenCenterX + size.width * 0.65f, size.height)
                )
            )

            // Specular radial glint hotspot tracking tilt
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        GoldLight.copy(alpha = 0.16f),
                        CyanLiquidity.copy(alpha = 0.05f),
                        Color.Transparent
                    ),
                    center = Offset(sheenCenterX, sheenCenterY),
                    radius = size.width * 0.68f
                )
            )

            // Subtle holographic guilloché rings behind portrait
            val ringCenter = Offset(size.width * 0.5f - tiltY * 0.6f, size.height * 0.36f + tiltX * 0.5f)
            for (r in 1..4) {
                drawCircle(
                    color = GoldPrimary.copy(alpha = 0.09f - r * 0.015f),
                    radius = (68 + r * 26).dp.toPx(),
                    center = ringCenter,
                    style = Stroke(width = 1.dp.toPx())
                )
            }

            // Corner precision brackets
            val pad = 16.dp.toPx()
            val len = 18.dp.toPx()
            val sw = 1.5.dp.toPx()
            drawLine(GoldPrimary.copy(0.55f), Offset(pad, pad), Offset(pad + len, pad), strokeWidth = sw)
            drawLine(GoldPrimary.copy(0.55f), Offset(pad, pad), Offset(pad, pad + len), strokeWidth = sw)
            drawLine(GoldPrimary.copy(0.55f), Offset(size.width - pad, pad), Offset(size.width - pad - len, pad), strokeWidth = sw)
            drawLine(GoldPrimary.copy(0.55f), Offset(size.width - pad, pad), Offset(size.width - pad, pad + len), strokeWidth = sw)
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top Row: Holographic EMV Gold Chip & VIP Seal (Parallax Layer 1)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        translationX = tiltY * 0.5f
                        translationY = -tiltX * 0.4f
                    },
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                HolographicEmvChip()

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(GoldPrimary.copy(alpha = 0.16f))
                        .border(1.dp, GoldPrimary.copy(alpha = 0.48f), RoundedCornerShape(10.dp))
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Verified,
                        contentDescription = null,
                        tint = GoldPrimary,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "HOLO VIP • ${cardConfig.birthdayDate.uppercase().take(12)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = GoldLight,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // Center: Sunny's Floating 3D Parallax Portrait Medallion + Photo Picker
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.graphicsLayer {
                    translationX = tiltY * 1.15f
                    translationY = -tiltX * 0.9f
                }
            ) {
                Box(contentAlignment = Alignment.BottomEnd) {
                    Box(
                        modifier = Modifier
                            .size(154.dp)
                            .clip(CircleShape)
                            .background(ObsidianVoid)
                            .border(2.6.dp, foilBrush, CircleShape)
                            .padding(5.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onUploadPhotoClick)
                            .testTag("sunny_photo_frame")
                    ) {
                        if (sunnyPhotoPath != null) {
                            AsyncImage(
                                model = File(sunnyPhotoPath),
                                contentDescription = stringResource(R.string.cd_sunny_portrait),
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Image(
                                painter = painterResource(id = R.drawable.img_sunny_portrait_placeholder_1797083424303),
                                contentDescription = stringResource(R.string.cd_sunny_portrait),
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }

                    Surface(
                        onClick = onUploadPhotoClick,
                        shape = CircleShape,
                        color = GoldPrimary,
                        shadowElevation = 6.dp,
                        modifier = Modifier
                            .size(44.dp)
                            .border(2.dp, ObsidianVoid, CircleShape)
                            .testTag("upload_sunny_photo_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.CameraAlt,
                                contentDescription = stringResource(R.string.cd_upload_photo),
                                tint = ObsidianVoid,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = if (sunnyPhotoPath != null) "Tap portrait to change photo" else "Tap camera to insert Sunny's photo",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary
                )
            }

            // Foreground Metallic Gold Foil Typography (Parallax Layer 2)
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.graphicsLayer {
                    translationX = tiltY * 0.85f
                    translationY = -tiltX * 0.65f
                }
            ) {
                Text(
                    text = "HAPPY BIRTHDAY,\n${cardConfig.recipientName.trim().uppercase().ifBlank { "SUNNY" }}",
                    style = MaterialTheme.typography.displaySmall.copy(
                        fontFamily = PlayfairDisplayFontFamily,
                        brush = foilBrush,
                        letterSpacing = 1.6.sp
                    ),
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.card_edition_subtitle),
                    style = MaterialTheme.typography.labelMedium,
                    color = EmeraldBullish,
                    letterSpacing = 1.1.sp,
                    textAlign = TextAlign.Center
                )
            }

            // Bottom Footer: Serial & Live Scannable App QR Code Badge
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(ObsidianVoid.copy(alpha = 0.78f))
                    .border(1.dp, GoldPrimary.copy(alpha = 0.36f), RoundedCornerShape(14.dp))
                    .clickable(onClick = onOpenQrStudio)
                    .padding(horizontal = 12.dp, vertical = 8.dp)
                    .testTag("card_front_qr_footer"),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "SCAN QR • TAP TO SHARE CARD",
                        style = MaterialTheme.typography.labelSmall,
                        color = CyanLiquidity,
                        fontSize = 9.sp
                    )
                    Text(
                        text = cardConfig.serialCode,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = GoldLight
                    )
                }
                if (qrBitmap != null) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color.White)
                            .padding(3.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            bitmap = qrBitmap.asImageBitmap(),
                            contentDescription = "Scannable SunnyQuant App QR Code",
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                } else {
                    Icon(
                        imageVector = Icons.Rounded.QrCode2,
                        contentDescription = "VIP Authenticity Badge",
                        tint = GoldPrimary,
                        modifier = Modifier.size(34.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun BirthdayCardBack(
    cardConfig: BirthdayCardConfig,
    shimmerPhase: Float,
    tiltX: Float,
    tiltY: Float,
    onUnlockTerminal: () -> Unit
) {
    val cardShape = RoundedCornerShape(26.dp)
    val foilBrush = Brush.linearGradient(
        colors = listOf(GoldDeep, GoldPrimary, GoldLight, EmeraldBullish.copy(alpha = 0.8f), CyanLiquidity.copy(alpha = 0.7f), GoldPrimary)
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .clip(cardShape)
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF141824), Color(0xFF0A0C12), Color(0xFF0E191C))
                )
            )
            .border(2.dp, foilBrush, cardShape)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            // Magnetic obsidian stripe at top
            drawRect(
                color = Color(0xFF050608),
                topLeft = Offset(0f, 24.dp.toPx()),
                size = Size(size.width, 38.dp.toPx())
            )
            drawLine(
                color = GoldPrimary.copy(alpha = 0.55f),
                start = Offset(0f, 24.dp.toPx()),
                end = Offset(size.width, 24.dp.toPx()),
                strokeWidth = 1.dp.toPx()
            )
            drawLine(
                color = GoldPrimary.copy(alpha = 0.35f),
                start = Offset(0f, 62.dp.toPx()),
                end = Offset(size.width, 62.dp.toPx()),
                strokeWidth = 1.dp.toPx()
            )

            // Reactive holographic sheen on back face
            val glowX = size.width * (0.5f - (tiltY / 28f) * 0.4f) + sin(shimmerPhase * 2f * PI).toFloat() * 40f
            val glowY = size.height * (0.68f + (tiltX / 22f) * 0.25f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        EmeraldBullish.copy(alpha = 0.16f),
                        GoldPrimary.copy(alpha = 0.08f),
                        Color.Transparent
                    ),
                    center = Offset(glowX, glowY),
                    radius = size.width * 0.72f
                )
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 78.dp, start = 24.dp, end = 24.dp, bottom = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.graphicsLayer {
                    translationX = -tiltY * 0.75f
                    translationY = -tiltX * 0.55f
                }
            ) {
                Text(
                    text = "A BIRTHDAY NOTE FOR ${cardConfig.recipientName.trim().uppercase().ifBlank { "SUNNY" }}",
                    style = MaterialTheme.typography.labelMedium,
                    color = GoldPrimary,
                    letterSpacing = 2.sp
                )
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = "“${cardConfig.customNote.trim().ifBlank { stringResource(R.string.card_back_note) }}”",
                    style = MaterialTheme.typography.displaySmall.copy(
                        fontFamily = PlayfairDisplayFontFamily,
                        fontStyle = FontStyle.Italic,
                        fontSize = 20.sp,
                        lineHeight = 30.sp
                    ),
                    color = TextPrimary,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(16.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = ObsidianSurfaceElevated.copy(alpha = 0.8f),
                    border = BorderStroke(1.dp, EmeraldBullish.copy(alpha = 0.35f))
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "UNLOCKED SUITE",
                            style = MaterialTheme.typography.labelSmall,
                            color = EmeraldBullish
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "3D Charts • AI Indicator Studio • Autonomous AI Trader • Trady • L-SMP",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                Button(
                    onClick = onUnlockTerminal,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = EmeraldBullish,
                        contentColor = ObsidianVoid
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("unlock_terminal_cta")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LockOpen,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.card_unlock_cta),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.6.sp
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "LIFETIME VIP LICENSE • ${cardConfig.birthdayDate.uppercase()}",
                    style = MaterialTheme.typography.labelSmall,
                    color = GoldPrimary.copy(alpha = 0.85f)
                )
            }
        }
    }
}

@Composable
private fun HolographicEmvChip() {
    Canvas(modifier = Modifier.size(width = 44.dp, height = 32.dp)) {
        val brush = Brush.linearGradient(
            colors = listOf(GoldDeep, GoldLight, CyanLiquidity.copy(alpha = 0.7f), GoldPrimary, GoldDeep)
        )
        drawRoundRect(
            brush = brush,
            cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
        )
        val lineColor = ObsidianVoid.copy(alpha = 0.55f)
        drawLine(lineColor, Offset(size.width * 0.35f, 0f), Offset(size.width * 0.35f, size.height), strokeWidth = 1.2.dp.toPx())
        drawLine(lineColor, Offset(size.width * 0.65f, 0f), Offset(size.width * 0.65f, size.height), strokeWidth = 1.2.dp.toPx())
        drawLine(lineColor, Offset(0f, size.height * 0.5f), Offset(size.width * 0.35f, size.height * 0.5f), strokeWidth = 1.2.dp.toPx())
        drawLine(lineColor, Offset(size.width * 0.65f, size.height * 0.5f), Offset(size.width, size.height * 0.5f), strokeWidth = 1.2.dp.toPx())
    }
}

@Composable
fun CandlestickWarpOverlay(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "warp")
    val progress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "warp_progress"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianVoid),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            for (i in 0 until 44) {
                val angle = (i * (360f / 44f)) * (PI / 180.0)
                val phase = ((progress + (i % 7) * 0.14f) % 1f)
                val innerR = 24f + phase * size.minDimension * 0.25f
                val outerR = innerR + 40f + phase * size.maxDimension * 0.55f
                val sx = cx + (cos(angle) * innerR).toFloat()
                val sy = cy + (sin(angle) * innerR).toFloat()
                val ex = cx + (cos(angle) * outerR).toFloat()
                val ey = cy + (sin(angle) * outerR).toFloat()

                val color = when {
                    i % 3 == 0 -> GoldPrimary
                    i % 2 == 0 -> EmeraldBullish
                    else -> CyanLiquidity
                }
                drawLine(
                    color = color.copy(alpha = (1f - phase * 0.4f).coerceIn(0.2f, 0.95f)),
                    start = Offset(sx, sy),
                    end = Offset(ex, ey),
                    strokeWidth = (2f + phase * 6f)
                )
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "UNLOCKING SUNNYQUANT 3D",
                style = MaterialTheme.typography.titleMedium,
                color = GoldLight,
                letterSpacing = 2.4.sp
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "LOADING AI INDICATOR STUDIO & AUTONOMOUS TRADER…",
                style = MaterialTheme.typography.labelSmall,
                color = EmeraldBullish
            )
        }
    }
}

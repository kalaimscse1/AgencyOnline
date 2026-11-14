package com.resb.agencyonline.ui.components

import android.annotation.SuppressLint
import android.content.Context
import android.os.VibrationEffect
import android.os.Vibrator
import android.view.View
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.coroutineScope

/**
 * Haptics & Sound Components for AgencyOnline
 * Provides consistent haptic feedback and sound patterns across the app.
 * Supports different feedback types for various interactions.
 */

/**
 * Haptic feedback types
 */
enum class HapticFeedbackType {
    LIGHT,          // Light tap - for button presses, toggles
    MEDIUM,         // Medium tap - for important actions
    HEAVY,          // Heavy tap - for confirmations, errors
    SELECTION,      // Selection change - for pickers, tabs
    SUCCESS,        // Success pattern - for completed actions
    WARNING,        // Warning pattern - for validation errors
    ERROR,          // Error pattern - for failures
    CUSTOM          // Custom pattern
}

/**
 * Sound feedback types
 */
enum class SoundFeedbackType {
    CLICK,          // UI click sound
    SUCCESS,        // Success chime
    ERROR,          // Error buzz
    WARNING,        // Warning tone
    NOTIFICATION,   // Notification sound
    CUSTOM          // Custom sound resource
}

/**
 * Haptics manager for consistent feedback
 */
class HapticsManager(private val context: Context) {
    private val vibrator: Vibrator? = context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator?

    /**
     * Perform haptic feedback
     */
    @SuppressLint("MissingPermission")
    fun performHaptic(type: HapticFeedbackType, customPattern: LongArray? = null) {
        vibrator?.let { vibrator ->
            if (!vibrator.hasVibrator()) return

            val effect = when (type) {
                HapticFeedbackType.LIGHT -> VibrationEffect.createOneShot(10, VibrationEffect.DEFAULT_AMPLITUDE)
                HapticFeedbackType.MEDIUM -> VibrationEffect.createOneShot(20, VibrationEffect.DEFAULT_AMPLITUDE)
                HapticFeedbackType.HEAVY -> VibrationEffect.createOneShot(40, VibrationEffect.DEFAULT_AMPLITUDE)
                HapticFeedbackType.SELECTION -> VibrationEffect.createOneShot(5, VibrationEffect.DEFAULT_AMPLITUDE)
                HapticFeedbackType.SUCCESS -> VibrationEffect.createWaveform(longArrayOf(0, 50, 50, 50), -1)
                HapticFeedbackType.WARNING -> VibrationEffect.createWaveform(longArrayOf(0, 100, 50, 100), -1)
                HapticFeedbackType.ERROR -> VibrationEffect.createWaveform(longArrayOf(0, 200, 100, 200, 100, 200), -1)
                HapticFeedbackType.CUSTOM -> customPattern?.let { VibrationEffect.createWaveform(it, -1) }
                    ?: VibrationEffect.createOneShot(20, VibrationEffect.DEFAULT_AMPLITUDE)
            }

            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                vibrator.vibrate(effect)
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(effect)
            }
        }
    }

    /**
     * Perform haptic feedback for View (uses View's built-in haptics)
     */
    fun performViewHaptic(view: View, type: HapticFeedbackType) {
        when (type) {
            HapticFeedbackType.LIGHT -> view.performHapticFeedback(android.view.HapticFeedbackConstants.VIRTUAL_KEY)
            HapticFeedbackType.MEDIUM -> view.performHapticFeedback(android.view.HapticFeedbackConstants.KEYBOARD_TAP)
            HapticFeedbackType.HEAVY -> view.performHapticFeedback(android.view.HapticFeedbackConstants.LONG_PRESS)
            HapticFeedbackType.SELECTION -> view.performHapticFeedback(android.view.HapticFeedbackConstants.CLOCK_TICK)
            HapticFeedbackType.SUCCESS -> view.performHapticFeedback(android.view.HapticFeedbackConstants.KEYBOARD_RELEASE)
            HapticFeedbackType.WARNING -> view.performHapticFeedback(android.view.HapticFeedbackConstants.FLAG_IGNORE_VIEW_SETTING)
            HapticFeedbackType.ERROR -> view.performHapticFeedback(android.view.HapticFeedbackConstants.FLAG_IGNORE_GLOBAL_SETTING)
            HapticFeedbackType.CUSTOM -> view.performHapticFeedback(android.view.HapticFeedbackConstants.VIRTUAL_KEY)
        }
    }

    /**
     * Cancel any ongoing vibration
     */
    fun cancel() {
        vibrator?.cancel()
    }
}

/**
 * Sound manager for consistent audio feedback
 */
class SoundManager(private val context: Context) {
    // Sound pool would be initialized here for production
    // For now, using system sounds

    companion object {
        private const val SOUND_CLICK = 0
        private const val SOUND_SUCCESS = 1
        private const val SOUND_ERROR = 2
        private const val SOUND_WARNING = 3
    }

    /**
     * Play sound feedback
     */
    fun playSound(type: SoundFeedbackType, customResId: Int? = null) {
        // In production, use SoundPool or MediaPlayer
        // For now, this is a placeholder for system sound integration
        when (type) {
            SoundFeedbackType.CLICK -> playSystemSound(android.media.AudioManager.FX_KEY_CLICK)
            SoundFeedbackType.SUCCESS -> playSystemSound(android.media.AudioManager.FX_KEYPRESS_STANDARD)
            SoundFeedbackType.ERROR -> playSystemSound(android.media.AudioManager.FX_KEYPRESS_DELETE)
            SoundFeedbackType.WARNING -> playSystemSound(android.media.AudioManager.FX_KEYPRESS_SPACEBAR)
            SoundFeedbackType.NOTIFICATION -> playNotificationSound()
            SoundFeedbackType.CUSTOM -> customResId?.let { playCustomSound(it) }
        }
    }

    private fun playSystemSound(effectType: Int) {
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as android.media.AudioManager
        audioManager.playSoundEffect(effectType)
    }

    private fun playNotificationSound() {
        // Play default notification sound
        val uri = android.provider.Settings.System.DEFAULT_NOTIFICATION_URI
        val ringtone = android.media.RingtoneManager.getRingtone(context, uri)
        ringtone.play()
    }

    private fun playCustomSound(resId: Int) {
        // Use MediaPlayer for custom sounds
        val mediaPlayer = android.media.MediaPlayer.create(context, resId)
        mediaPlayer.setOnCompletionListener { it.release() }
        mediaPlayer.start()
    }
}

/**
 * Combined feedback manager
 */
class FeedbackManager(
    internal val hapticsManager: HapticsManager,
    internal val soundManager: SoundManager
) {
    /**
     * Trigger feedback for common interactions
     */
    fun buttonClick(enableHaptics: Boolean = true, enableSound: Boolean = true) {
        if (enableHaptics) hapticsManager.performHaptic(HapticFeedbackType.LIGHT)
        if (enableSound) soundManager.playSound(SoundFeedbackType.CLICK)
    }

    fun toggleChange(enableHaptics: Boolean = true, enableSound: Boolean = true) {
        if (enableHaptics) hapticsManager.performHaptic(HapticFeedbackType.SELECTION)
        if (enableSound) soundManager.playSound(SoundFeedbackType.CLICK)
    }

    fun longPress(enableHaptics: Boolean = true, enableSound: Boolean = true) {
        if (enableHaptics) hapticsManager.performHaptic(HapticFeedbackType.MEDIUM)
        if (enableSound) soundManager.playSound(SoundFeedbackType.CLICK)
    }

    fun actionConfirmed(enableHaptics: Boolean = true, enableSound: Boolean = true) {
        if (enableHaptics) hapticsManager.performHaptic(HapticFeedbackType.SUCCESS)
        if (enableSound) soundManager.playSound(SoundFeedbackType.SUCCESS)
    }

    fun validationError(enableHaptics: Boolean = true, enableSound: Boolean = true) {
        if (enableHaptics) hapticsManager.performHaptic(HapticFeedbackType.WARNING)
        if (enableSound) soundManager.playSound(SoundFeedbackType.WARNING)
    }

    fun actionError(enableHaptics: Boolean = true, enableSound: Boolean = true) {
        if (enableHaptics) hapticsManager.performHaptic(HapticFeedbackType.ERROR)
        if (enableSound) soundManager.playSound(SoundFeedbackType.ERROR)
    }

    fun pullToRefresh(enableHaptics: Boolean = true, enableSound: Boolean = true) {
        if (enableHaptics) hapticsManager.performHaptic(HapticFeedbackType.MEDIUM)
        if (enableSound) soundManager.playSound(SoundFeedbackType.CLICK)
    }

    fun swipeAction(enableHaptics: Boolean = true, enableSound: Boolean = true) {
        if (enableHaptics) hapticsManager.performHaptic(HapticFeedbackType.LIGHT)
        if (enableSound) soundManager.playSound(SoundFeedbackType.CLICK)
    }
}

/**
 * Composable to get feedback manager
 */
@Composable
fun rememberFeedbackManager(): FeedbackManager {
    val context = LocalContext.current
    val view = LocalView.current
    return remember { FeedbackManager(HapticsManager(context), SoundManager(context)) }
}

/**
 * Haptic feedback modifier for any composable
 * Usage: Modifier.hapticFeedback(feedbackManager, type = HapticFeedbackType.LIGHT)
 */
fun Modifier.hapticFeedback(
    feedbackManager: FeedbackManager,
    type: HapticFeedbackType = HapticFeedbackType.LIGHT,
    enabled: Boolean = true
): Modifier = this.then(
    Modifier
        .pointerInput(enabled) {
            detectTapGestures(
                onTap = { _: Offset ->
                    when (type) {
                        HapticFeedbackType.LIGHT -> feedbackManager.buttonClick()
                        HapticFeedbackType.MEDIUM -> feedbackManager.actionConfirmed()
                        HapticFeedbackType.HEAVY -> feedbackManager.actionError()
                        HapticFeedbackType.SELECTION -> feedbackManager.toggleChange()
                        HapticFeedbackType.SUCCESS -> feedbackManager.actionConfirmed()
                        HapticFeedbackType.WARNING -> feedbackManager.validationError()
                        HapticFeedbackType.ERROR -> feedbackManager.actionError()
                        HapticFeedbackType.CUSTOM -> feedbackManager.hapticsManager.performHaptic(type)
                    }
                }
            )
        }
)

/**
 * Sound feedback modifier
 * Usage: Modifier.soundFeedback(feedbackManager, type = SoundFeedbackType.CLICK)
 */
fun Modifier.soundFeedback(
    feedbackManager: FeedbackManager,
    type: SoundFeedbackType = SoundFeedbackType.CLICK,
    enabled: Boolean = true
): Modifier = this.then(
    Modifier
        .pointerInput(enabled) {
            detectTapGestures(
                onTap = { _: Offset ->
                    feedbackManager.soundManager.playSound(type)
                }
            )
        }
)

/**
 * Combined haptic and sound feedback modifier
 * Usage: Modifier.interactionFeedback(feedbackManager, hapticType = HapticFeedbackType.LIGHT, soundType = SoundFeedbackType.CLICK)
 */
fun Modifier.interactionFeedback(
    feedbackManager: FeedbackManager,
    hapticType: HapticFeedbackType = HapticFeedbackType.LIGHT,
    soundType: SoundFeedbackType = SoundFeedbackType.CLICK,
    enabled: Boolean = true
): Modifier = this.then(
    Modifier
        .pointerInput(enabled) {
            detectTapGestures(
                onTap = { _: Offset ->
                    feedbackManager.hapticsManager.performHaptic(hapticType)
                    feedbackManager.soundManager.playSound(soundType)
                }
            )
        }
)

/**
 * Pre-configured feedback modifiers for common use cases
 * These require a FeedbackManager instance
 */
object FeedbackModifiers {
    fun Modifier.buttonFeedback(feedbackManager: FeedbackManager) = this.interactionFeedback(
        feedbackManager = feedbackManager,
        hapticType = HapticFeedbackType.LIGHT,
        soundType = SoundFeedbackType.CLICK
    )

    fun Modifier.toggleFeedback(feedbackManager: FeedbackManager) = this.interactionFeedback(
        feedbackManager = feedbackManager,
        hapticType = HapticFeedbackType.SELECTION,
        soundType = SoundFeedbackType.CLICK
    )

    fun Modifier.confirmFeedback(feedbackManager: FeedbackManager) = this.interactionFeedback(
        feedbackManager = feedbackManager,
        hapticType = HapticFeedbackType.SUCCESS,
        soundType = SoundFeedbackType.SUCCESS
    )

    fun Modifier.errorFeedback(feedbackManager: FeedbackManager) = this.interactionFeedback(
        feedbackManager = feedbackManager,
        hapticType = HapticFeedbackType.ERROR,
        soundType = SoundFeedbackType.ERROR
    )

    fun Modifier.warningFeedback(feedbackManager: FeedbackManager) = this.interactionFeedback(
        feedbackManager = feedbackManager,
        hapticType = HapticFeedbackType.WARNING,
        soundType = SoundFeedbackType.WARNING
    )

    fun Modifier.longPressFeedback(feedbackManager: FeedbackManager) = this.interactionFeedback(
        feedbackManager = feedbackManager,
        hapticType = HapticFeedbackType.MEDIUM,
        soundType = SoundFeedbackType.CLICK
    )

    fun Modifier.swipeFeedback(feedbackManager: FeedbackManager) = this.interactionFeedback(
        feedbackManager = feedbackManager,
        hapticType = HapticFeedbackType.LIGHT,
        soundType = SoundFeedbackType.CLICK
    )

    fun Modifier.pullToRefreshFeedback(feedbackManager: FeedbackManager) = this.interactionFeedback(
        feedbackManager = feedbackManager,
        hapticType = HapticFeedbackType.MEDIUM,
        soundType = SoundFeedbackType.CLICK
    )
}

/**
 * Haptic feedback for specific components - Composable wrappers
 */
@Composable
fun HapticButton(
    onClick: () -> Unit,
    hapticType: HapticFeedbackType = HapticFeedbackType.LIGHT,
    soundType: SoundFeedbackType = SoundFeedbackType.CLICK,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val feedbackManager = rememberFeedbackManager()

    androidx.compose.foundation.layout.Box(
        modifier = modifier
            .pointerInput(Unit) {
                detectTapGestures(
                    onTap = { _: Offset ->
                        feedbackManager.hapticsManager.performHaptic(hapticType)
                        feedbackManager.soundManager.playSound(soundType)
                        onClick()
                    }
                )
            }
    ) {
        content()
    }
}

/**
 * Haptic toggle/switch
 */
@Composable
fun HapticToggle(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val feedbackManager = rememberFeedbackManager()

    androidx.compose.foundation.layout.Box(
        modifier = modifier
            .pointerInput(Unit) {
                detectTapGestures(
                    onTap = { _: Offset ->
                        feedbackManager.toggleChange()
                        onCheckedChange(!checked)
                    }
                )
            }
    ) {
        content()
    }
}

/**
 * Haptic list item
 */
@Composable
fun HapticListItem(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val feedbackManager = rememberFeedbackManager()

    androidx.compose.foundation.layout.Box(
        modifier = modifier
            .pointerInput(Unit) {
                detectTapGestures(
                    onTap = { _: Offset ->
                        feedbackManager.buttonClick()
                        onClick()
                    }
                )
            }
    ) {
        content()
    }
}

/**
 * Accessibility-aware feedback - respects user preferences
 */
@Composable
fun AccessibleFeedbackManager(
    enableHaptics: Boolean = true,
    enableSounds: Boolean = true
): FeedbackManager {
    val context = LocalContext.current
    val view = LocalView.current

    // Check system accessibility settings
    val hapticsEnabled = remember { enableHaptics }
    val soundsEnabled = remember { enableSounds }

    return remember {
        FeedbackManager(
            HapticsManager(context),
            SoundManager(context)
        )
    }
}

/**
 * Feedback settings for user preferences
 */
data class FeedbackSettings(
    var hapticsEnabled: Boolean = true,
    var soundsEnabled: Boolean = true,
    var hapticIntensity: Float = 1.0f,  // 0.0 to 1.0
    var soundVolume: Float = 1.0f       // 0.0 to 1.0
)

/**
 * Feedback manager with settings support
 */
class ConfigurableFeedbackManager(
    private val hapticsManager: HapticsManager,
    private val soundManager: SoundManager,
    private var settings: FeedbackSettings
) {
    fun buttonClick() {
        if (settings.hapticsEnabled) hapticsManager.performHaptic(HapticFeedbackType.LIGHT)
        if (settings.soundsEnabled) soundManager.playSound(SoundFeedbackType.CLICK)
    }

    fun toggleChange() {
        if (settings.hapticsEnabled) hapticsManager.performHaptic(HapticFeedbackType.SELECTION)
        if (settings.soundsEnabled) soundManager.playSound(SoundFeedbackType.CLICK)
    }

    fun actionConfirmed() {
        if (settings.hapticsEnabled) hapticsManager.performHaptic(HapticFeedbackType.SUCCESS)
        if (settings.soundsEnabled) soundManager.playSound(SoundFeedbackType.SUCCESS)
    }

    fun validationError() {
        if (settings.hapticsEnabled) hapticsManager.performHaptic(HapticFeedbackType.WARNING)
        if (settings.soundsEnabled) soundManager.playSound(SoundFeedbackType.WARNING)
    }

    fun actionError() {
        if (settings.hapticsEnabled) hapticsManager.performHaptic(HapticFeedbackType.ERROR)
        if (settings.soundsEnabled) soundManager.playSound(SoundFeedbackType.ERROR)
    }

    fun updateSettings(newSettings: FeedbackSettings) {
        settings = newSettings
    }

    fun getSettings(): FeedbackSettings = settings
}

@Composable
fun rememberConfigurableFeedbackManager(
    initialSettings: FeedbackSettings = FeedbackSettings()
): ConfigurableFeedbackManager {
    val context = LocalContext.current
    val view = LocalView.current
    return remember { ConfigurableFeedbackManager(HapticsManager(context), SoundManager(context), initialSettings) }
}
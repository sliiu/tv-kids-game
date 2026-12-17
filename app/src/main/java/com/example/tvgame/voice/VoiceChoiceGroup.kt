package com.example.tvgame.voice

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf

class VoiceChoiceSlot(
    var aliases: List<String>,
    var select: () -> Unit
)

class VoiceChoiceRegistrar {
    private val _slots = mutableStateListOf<VoiceChoiceSlot>()
    val slots: List<VoiceChoiceSlot> get() = _slots

    fun register(slot: VoiceChoiceSlot) {
        _slots.add(slot)
    }

    fun unregister(slot: VoiceChoiceSlot) {
        _slots.remove(slot)
    }
}

val LocalVoiceAnswerController = staticCompositionLocalOf<VoiceAnswerController?> { null }

val LocalVoiceChoiceRegistrar = staticCompositionLocalOf<VoiceChoiceRegistrar?> { null }

/**
 * Marks a left-to-right row of [com.example.tvgame.ui.components.ToyFocusCard]
 * as voice-answerable. Cards register themselves in composition order.
 */
@Composable
fun VoiceChoiceGroup(
    enabled: Boolean,
    content: @Composable () -> Unit
) {
    val controller = LocalVoiceAnswerController.current
    val registrar = remember { VoiceChoiceRegistrar() }
    val owner = remember { Any() }
    val slots = registrar.slots

    DisposableEffect(controller, enabled, slots.size, slots.joinToString { it.aliases.joinToString(",") }) {
        if (controller != null && enabled && slots.isNotEmpty()) {
            val snapshot = slots.toList()
            controller.attach(
                owner = owner,
                binding = VoiceAnswerController.Binding(
                    optionCount = snapshot.size,
                    aliases = { snapshot.map { it.aliases } },
                    onSelect = { idx -> snapshot.getOrNull(idx)?.select?.invoke() }
                )
            )
        } else {
            controller?.detach(owner)
        }
        onDispose { controller?.detach(owner) }
    }

    CompositionLocalProvider(LocalVoiceChoiceRegistrar provides registrar) {
        content()
    }
}

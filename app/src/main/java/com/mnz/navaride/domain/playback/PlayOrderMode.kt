package com.mnz.navaride.domain.playback

/** Single three-state playback order: sequential, shuffled, or repeating one track. */
enum class PlayOrderMode {
    NORMAL, SHUFFLE, REPEAT_ONE;

    fun next(): PlayOrderMode = entries[(ordinal + 1) % entries.size]

    val shuffle: Boolean get() = this == SHUFFLE

    /** NORMAL and SHUFFLE loop the whole list so playback continues in the car. */
    val repeatMode: RepeatMode get() = if (this == REPEAT_ONE) RepeatMode.ONE else RepeatMode.ALL

    companion object {
        fun from(shuffle: Boolean, repeat: RepeatMode): PlayOrderMode = when {
            repeat == RepeatMode.ONE -> REPEAT_ONE
            shuffle -> SHUFFLE
            else -> NORMAL
        }
    }
}

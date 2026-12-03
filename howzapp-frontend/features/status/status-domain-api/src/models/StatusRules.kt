package com.techullurgy.howzapp.feature.status.domain.api.models

import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

/** The fixed rules of a status. */
object StatusRules {
    /** A status disappears this long after it was created. */
    val Lifetime: Duration = 24.hours

    /** How long an image is shown. */
    val ImageDuration: Duration = 10.seconds

    /** The longest video that can be posted; longer ones are never played past this. */
    val MaxVideoDuration: Duration = 30.seconds

    /** The longest voice recording that can be posted. */
    val MaxAudioDuration: Duration = 30.seconds

    /** Text is shown for [TextBaseDuration] plus [TextPerCharacter] per character, within bounds. */
    val TextBaseDuration: Duration = 2.seconds
    val TextPerCharacter: Duration = 80.milliseconds
    val TextMinDuration: Duration = 5.seconds
    val TextMaxDuration: Duration = 30.seconds

    const val MaxTextLength = 700
}

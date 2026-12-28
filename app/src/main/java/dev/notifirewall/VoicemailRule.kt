package dev.notifirewall

/**
 * Decides whether a notification is the carrier voicemail one.
 *
 * Deliberately avoids title and text, which are translated and can be shared with other
 * notifications. Missed calls and SIM alerts from the same package must never match.
 */
object VoicemailRule {
    const val PHONE_PACKAGE = "com.android.phone"

    /** Samsung posts voicemail on the general "SIM 1"/"SIM 2" channels, marked by this group. */
    private const val SAMSUNG_GROUP = "VOICE_MAIL_GROUP_KEY"

    /** Stock Android posts voicemail on its own channel. */
    private const val AOSP_CHANNEL = "voiceMail"

    fun matches(packageName: String, group: String?, channelId: String?): Boolean =
        packageName == PHONE_PACKAGE && (group == SAMSUNG_GROUP || channelId == AOSP_CHANNEL)
}

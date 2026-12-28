package dev.notifirewall

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VoicemailRuleTest {
    private val phone = VoicemailRule.PHONE_PACKAGE

    @Test fun matchesSamsungVoicemailOnBothSims() {
        assertTrue(VoicemailRule.matches(phone, "VOICE_MAIL_GROUP_KEY", "SIM 1"))
        assertTrue(VoicemailRule.matches(phone, "VOICE_MAIL_GROUP_KEY", "SIM 2[SEC_SIM2]"))
    }

    @Test fun matchesStockAndroidVoicemail() =
        assertTrue(VoicemailRule.matches(phone, null, "voiceMail"))

    @Test fun ignoresOtherPhoneNotificationsOnTheSameChannel() {
        assertFalse(VoicemailRule.matches(phone, null, "SIM 1"))
        assertFalse(VoicemailRule.matches(phone, "MISSED_CALL", "SIM 1"))
        assertFalse(VoicemailRule.matches(phone, null, "callForwardNew"))
    }

    @Test fun ignoresOtherPackages() =
        assertFalse(VoicemailRule.matches("com.example", "VOICE_MAIL_GROUP_KEY", "voiceMail"))
}

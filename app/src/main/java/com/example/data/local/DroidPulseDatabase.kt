package com.example.data.local

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
  entities = [
    SnapshotHistoryEntity::class,
    ThreatSignatureEntity::class,
    SecurityLogEntity::class,
  ],
  version = 2,
  exportSchema = false,
)
abstract class DroidPulseDatabase : RoomDatabase() {
  abstract fun snapshotHistoryDao(): SnapshotHistoryDao
  abstract fun threatSignatureDao(): ThreatSignatureDao
  abstract fun securityLogDao(): SecurityLogDao

  companion object {
    val PREPOPULATED_THREATS: List<ThreatSignatureEntity> = listOf(
      ThreatSignatureEntity(
        packageName = "com.android.provider.telephony.fake",
        certSha256 = null,
        familyName = "FakeTelephony.SmsStealer",
        severity = "CRITICAL",
        description = "Known SMS interception trojan masquerading as a system telephony provider.",
      ),
      ThreatSignatureEntity(
        packageName = "com.system.service.update.helper",
        certSha256 = null,
        familyName = "SpyAgent.Updater",
        severity = "CRITICAL",
        description = "Disguised updater package linked to unauthorized accessibility and screen capture abuse.",
      ),
      ThreatSignatureEntity(
        packageName = "com.flashlight.pro.bright.ads",
        certSha256 = null,
        familyName = "HiddenAds.Flashlight",
        severity = "WARNING",
        description = "Aggressive adware family abusing background launch and overlay permissions.",
      ),
      ThreatSignatureEntity(
        packageName = "com.clean.master.boost.fake",
        certSha256 = null,
        familyName = "Scareware.FakeCleaner",
        severity = "WARNING",
        description = "Deceptive booster package known for false threat alerts and intrusive billing prompts.",
      ),
      ThreatSignatureEntity(
        packageName = "com.joker.billing.dropper",
        certSha256 = null,
        familyName = "Joker.BillingTrojan",
        severity = "CRITICAL",
        description = "Known WAP billing fraud dropper subscribing users via hidden webviews.",
      ),
      ThreatSignatureEntity(
        packageName = "com.droidpulse.eicar.test",
        certSha256 = "e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855",
        familyName = "TestSignature.Verification",
        severity = "CRITICAL",
        description = "Offline signature verification benchmark entry.",
      ),
      ThreatSignatureEntity(
        packageName = null,
        certSha256 = "9f86d081884c7d659a2feaa0c55ad015a3bf4f1b2b0b822cd15d6c15b0f00a08",
        familyName = "CompromisedKey.DebugTest",
        severity = "CRITICAL",
        description = "Sample compromised signing certificate hash for offline DB matching.",
      ),
    )
  }
}

package com.ledgerline.journal.ui.screens.settings

import com.ledgerline.journal.data.model.Trade
import com.ledgerline.journal.data.model.UserProfile

/** A backup contains preferences but must not replace the current sign-in identity. */
internal fun restoredProfile(backup: UserProfile, current: UserProfile): UserProfile = backup.copy(
    uid = current.uid, email = current.email, displayName = current.displayName, photoUrl = current.photoUrl,
)

/** File and Drive backups do not contain images; retain device references for matching IDs. */
internal fun restoredTrade(backup: Trade, screenshots: Map<String, String?>): Trade =
    backup.copy(screenshotUri = screenshots[backup.id])

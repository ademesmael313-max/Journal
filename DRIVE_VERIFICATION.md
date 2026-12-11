# Direct Google Drive backup verification

This flow needs an Android device with Google Play services and a configured Firebase/Google Cloud project. The project must have the Drive API enabled, a correctly configured OAuth consent screen, and the appropriate Android OAuth client and signing certificate. Test accounts may need to be added to the consent screen. Do not share credentials or backup files.

1. Use a disposable test journal. Add a trade and a playbook; export a separate JSON file as a safety copy. Screenshots are device-only and not backed up.
2. In Settings choose **Back up to Google Drive**. Select a test Google account, grant app-data permission, and check the account shown in the confirmation. Complete the backup.
3. Change a test trade or preference, then repeat the backup. Each operation creates a separate hidden app-data file. The app restores the newest file; it does not automatically delete old files.
4. Change the same data again and choose **Restore from Google Drive**, selecting the same account. Confirm and verify the newest backup's data returns and the current journal identity remains intact. Other trade IDs remain; matching IDs are overwritten. Existing local screenshot references for matching IDs are retained.
5. Try cancelling authorization, denying the scope, choosing an account without a backup, and disconnecting the network. Check that errors are reported and the app remains usable.
6. Test file export and restore, a screenshot after restarting the app, and restore with matching trade IDs. Test an account different from the journal sign-in only with disposable data; the selected Drive account receives the backup.

Restore is not atomic: if a save fails, earlier trades may already have been restored. Verify no unintended data loss on a disposable account. The direct Drive flow has not yet been verified on a device.

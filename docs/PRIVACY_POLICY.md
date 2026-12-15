# Privacy Policy — Motorcycle Maintenance Tracker

Effective date: 2026-12-16

Motorcycle Maintenance Tracker is a local-first Android application. It does not require an account and does not upload application data to a developer-operated server.

## Data stored on device

The app stores motorcycle profiles, odometer and service history, expenses, tire data, license-document expiry information, custom oil and tire products, component preferences, reminder settings, and backup/restore state in local Room/SQLite storage and Android app preferences.

Motorcycle photos and photos attached to custom or catalog products are stored compressed as WebP files in the app private `filesDir/images` directory. The app does not expose these private files to other apps unless the user explicitly exports them.

## Backups

JSON v1–v7 and ZIP v8 backups are created locally and only leave the device when the user explicitly chooses an export destination or shares it through Android. ZIP v8 contains `backup.json` and an `images/` folder. Restore replaces the app data atomically; it does not merge with existing records.

The local M35 packer runs on the owner's computer. It does not upload files or send data to any network service.

## Notifications and permissions

The app may request notification permission to show maintenance and document reminders. It may request photo/image access only when the user chooses an image. Location, contacts, microphone, camera, and account permissions are not required.

## Retention and deletion

Personal data remains in local app storage until the user deletes it, removes an attached photo, restores a backup, or uninstalls the app. Uninstalling the app removes private app storage, subject to Android behavior for externally exported backups.

## Third parties

The APK does not send personal data to a third-party analytics or advertising service. No public privacy-policy URL is configured until approved by the app owner.

## Contact

Public contact details are intentionally placeholder values until the owner provides them. No telephone number, license number, plate number, or personal identity is embedded in this policy.

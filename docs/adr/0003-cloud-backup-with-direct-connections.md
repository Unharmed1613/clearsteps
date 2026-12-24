# Cloud backup with direct connections

After 1.0, clearsteps connects directly to Koofr, Google Drive and Dropbox, as clearnotes does. The owner agreed to the internet permission for this purpose only. It arrives with the feature, so 1.0 ships without it.

Status: accepted on 2026-12-24, planned for after 1.0.

## Considered options

- **Writing a file through the providers' own apps:** works without the internet permission, but needs those apps installed. The owner chose the direct connection.
- **Syncing several devices:** rejected, steps could be counted twice.

## Consequences

- Backups are encrypted on the phone with the person's own password before upload. A lost password means a lost backup.
- Each provider needs its own app registration.
- Uploading needs explicit consent, and the data safety form in Google Play changes.

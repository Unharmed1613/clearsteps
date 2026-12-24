# clearsteps

A plain step counter: people see today's steps and how they compare with their own usual day. Terms marked "planned" are agreed but not part of version 1.0.

## Language

### Counting

**Steps**:
The number of steps counted in a period, over all devices, without double counting.
_Avoid_: Activity, score

**Source**:
What counted the **Steps**: the phone or a watch, as reported by Health Connect.
_Avoid_: Provider, tracker

**No data**:
A period in which nothing was counted. Never shown as 0 **Steps**.
_Avoid_: Empty, zero

**Gap**:
A stretch of **No data** where **Steps** would be expected. It leads to the help for missing steps.

**Manual entry** (planned):
**Steps** a person adds by hand. Always recognizable as such.
_Avoid_: Correction

### Comparing

**Usual day**:
The median of the same weekday over the last 8 weeks. With fewer than 4 such days, the median of all days; with fewer than 7 days in total there is none.
_Avoid_: Average, normal day

**Day line**:
Today's **Steps** as a curve over the day, with the **Usual day** behind it.

**Insight** (planned):
A sentence about a pattern in a person's own history. The daily sentence about the **Usual day** is not an insight.

### Goals

**Goal**:
The number of **Steps** a person wants to reach, per day or (planned) per week, never both at once. It can be off.
_Avoid_: Target, limit

**Streak** (planned):
**Goals** reached in a row, in days or weeks. Same rules as in clearhabits.
_Avoid_: Chain

**Pause day** (planned):
A day marked as holiday or illness. It counts neither against the **Goal** and **Streak** nor for the **Usual day**.
_Avoid_: Rest day, freeze

### Keeping data

**Backup file**:
A JSON file with everything, saved and read back by hand.
_Avoid_: Export, sync

**Cloud backup** (planned):
An encrypted copy sent once a day to Koofr, Google Drive or Dropbox. It only restores, it never merges devices.
_Avoid_: Sync

**Google backup** (planned):
Android's own backup, off by default. Not the same as a **Cloud backup** on Google Drive.

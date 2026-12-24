# Count with Health Connect, from Android 14

From Android 14 with SDK extension 20, Health Connect counts steps on the device once an app may read them. We only read, so there is no permanent service, no fixed notification and little battery use. The price is that older phones are left out at first, unlike in clearsum (Android 8).

Status: accepted on 2026-12-24, subject to a one-day counting test on a real phone before building.

## Considered options

- **Own sensor service from Android 8:** needs a foreground service with a notification and a separate declaration in Google Play.
- **Recording API from Android 8:** no account needed, but it depends on Google Play services.

## Consequences

- Totals always come from Health Connect's aggregation, never from adding records up, or phone and watch would count twice.
- Phones on Android 14 without extension 20 need an explanation instead of a 0.

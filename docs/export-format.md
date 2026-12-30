# Backup file

clearsteps saves everything as one JSON file, named `clearsteps-YYYY-MM-DD.json`. The file is not
encrypted. This is a public contract: old files stay readable.

```json
{ "app": "clearsteps", "formatVersion": 1,
  "settings": { "heightCm": 175, "weightKg": 70.0, "stepLengthCm": null, "units": "metric" },
  "goals": [ { "validFrom": "2026-12-30", "steps": 7000 } ],
  "days": { "2026-12-30": { "9": 1200, "10": 340 } } }
```

| Field | Meaning | Allowed |
| --- | --- | --- |
| `formatVersion` | goes up only when an older app would misread the file | 1 |
| `heightCm`, `weightKg`, `stepLengthCm` | null or missing = not given | 100–250, 25–300, 30–150 |
| `units` | `metric` or `imperial` | |
| `goals` | the daily goal from `validFrom` on; `steps` null = off | 500–100,000 |
| `days` | per day the hours with data, local time; an hour without data is missing | hour 0–23, steps 0–1,000,000 |

Unknown fields are ignored. A file with any value outside of these bounds is refused as a whole.
Reading a file replaces history, goals and body data. Files over 8 MB are refused.

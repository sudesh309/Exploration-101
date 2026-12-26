# Baby words (about 9 to 24 months)

A guide for **parents**, not for babies. The World Health Organization does not recommend
screen time for 1-year-olds, so this page has nothing for a baby to watch or tap: no sound,
video, pictures or animation. The parent reads it, puts the phone away and uses it in daily life.

Open it from **Who is learning today?** or from the grown-ups settings. The grown-up check comes first.

* **This week's words:** three words, repeated for a week. A word marked **Says** is replaced at once.
* **Today's activities:** one from each area: talking, thinking, moving, and behaviour and feelings.
  **Show all activities** lists the whole library.
* **Word journal:** mark what the baby understands or says, add family words (names, pets, toys)
  and add each word in the home language. It is stored only on the phone, in `files/baby/journal.json`.
* **Daily habits:** advice for parents, and when to talk to a doctor.

The journal holds one baby's words.

## Adding words and activities

Edit `app/src/main/assets/baby/words.json` and rebuild. No code changes are needed.

```json
{
  "words": [ { "id": "ball", "word": "Ball", "category": "Play", "play": "Roll a ball and say..." } ],
  "activities": [ { "id": "dance-time", "area": "Moving and coordination", "title": "Dance together",
                    "moment": "Any time", "steps": "Play or sing one song..." } ]
}
```

Every field is required and ids must be unique. Keep ids unchanged once released, because the
journal refers to them. A new `area` name adds a new area to the daily plan. Unit tests check this file.

## Sources

* [WHO guidelines on physical activity, sedentary behaviour and sleep for children under 5](https://www.who.int/publications/i/item/9789241550536):
  screen time, movement, sleep and time strapped in.
* [CDC milestones by 15 months](https://www.cdc.gov/act-early/milestones/15-months.html) and
  [by 18 months](https://www.cdc.gov/act-early/milestones/18-months.html).

This is general guidance, not medical advice, and has not been reviewed by a clinician.

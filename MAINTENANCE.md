## Principles

**1. Aim for less maintenance.** If a ready-made solution exists for something, use it. Avoid writing stfu-specific code where possible, i.e. when the alternatives behave very differently. Even then, only when it is cheap. Prefer (in order):

1. Wynn's commands
2. Using the wynntils dependency
3. Depending on some other mod
4. A chat pattern of our own.
5. A mixin.

As an example, stfu uses wynn's `/toggle ghosts none` to deal with ghosts, instead of effecting the same ourselves.

**2. Avoid duplication** Before helpers, try to find similar things in Wynntils, Minecraft, or anywhere else. Only if one does not exist, write it here. Then use it; if a second class needs something, it should depend on a shared helper.

## Structure

Everything is in `net.wenweia.wynn.stfu`.

| Package | What is in it |
|---|---|
| `config` | The rows (`Toggle`), their groups and tooltips, and the saved settings |
| `ui` | The settings screen, and the commands |
| `chat` | Wynncraft's wording (`LinePatterns`), and the decision to hide a line (`ChatFilter`, `LateGate`). Also sending commands (`SentCommands`) |
| `domain.identity` | Who a line is from, and looking up accounts |
| `domain.access` | Whether that person is allowed past |
| `gameplay` | Hiding the players on your world, and Wynncraft's own coordinates |
| `integrations.settings` | Rows that work through a Wynncraft command or another mod's setting |
| `integrations.hooks` | Recognising the lines of other mods |
| `util` | Files and logging |
| `mixin` | The only two mixins |

## Common churn

- **Wynncraft changed a message:** fix its line in `LinePatterns`.
- **A new row:** add it to `Toggle`. Then give it a line in `LinePatterns`, or in `BorrowedSettings` if Wynntils can already do it.
- **Stream Hider or skin overrides changed:** the disguise row turns grey and says so. `Disguise` lists the settings it needs, and `InstalledMods` reaches them.
- **Some dependency updates:** check that relevant rows still work in the targeted version.
- **Another mod's join message:** add the mod's id, its name and a piece of the text to `SimpleMotds`. The tooltip of "Mod MOTDs" lists it for everyone who has that mod.
- **Another guild mod:** write a `ModHook` like `VetsmodHook`, and add it to `ModHooks` with the name of its guild. If it is in the list of unsupported ones there, take it out.
- **A new version:** change `mod_version` in `gradle.properties`. The settings screen reads it from there.

## Building and testing

`./gradlew build` formats nothing but checks the formatting, runs the tests, and puts the jar in `build/libs`. `./gradlew spotlessApply` formats.

After a Wynncraft update, play for a while and then run your own logs through the patterns:

```
./gradlew test --tests '*LogReplayTest' '-PstfuLogs=<your logs folder>'
```
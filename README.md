# KeyCombo (Minecraft Fabric Mod)

A client-side Minecraft Fabric mod that lets you **combine multiple key presses into one single trigger key**, with a **custom delay for every step**.

## What it does

- Press **`K`** to open the KeyCombo menu.
- Create macros with:
  - **One trigger key** (the single key you press)
  - **Multiple action steps** (keys/mouse buttons to run in order)
  - **A delay (ms) for every step** (wait after each key press)
- Works as a **client-side** mod (put it in your `mods` folder).

## Example

Trigger key: `R`

Steps:
1. Press `1` → delay `100 ms`
2. Press `2` → delay `150 ms`
3. Press `Right Click` → delay `200 ms`

Now pressing `R` once runs that whole sequence.

## Controls

- **`K`** — open the macro menu (configurable in Minecraft Controls)
- In the menu:
  - **+ Add Macro** — create a new macro
  - **Edit** — set trigger key, add/remove/reorder steps, set delay per step
  - **ON/OFF** — enable/disable a macro
  - **X** — delete a macro

### Binding keys

When editing a macro:
- Click the **Trigger Key** button (or a step key button), then press any keyboard key or mouse button to bind it.
- Press **ESC** while binding to unbind (set to "Not bound").

## Requirements

- Minecraft **1.21.11**
- [Fabric Loader](https://fabricmc.net/) (any version that supports Minecraft 1.21.11)
- [Fabric API](https://modrinth.com/mod/fabric-api) (for 1.21.11)
- Java **21**

## Build (make the `.jar`)

This project uses the standard Fabric/Gradle setup.

```bash
./gradlew build
```

The built mod jar will be in:

```
build/libs/keycombo-1.0.0.jar
```

> Note: building requires internet access to download Minecraft/Fabric dependencies (Maven repositories).

## Install

1. Install Fabric Loader for Minecraft 1.21.11.
2. Put `fabric-api` and `keycombo-1.0.0.jar` into your `.minecraft/mods` folder.
3. Launch Minecraft (Fabric profile).
4. Press **K** in-game to configure your key combos.

## Notes / limitations

- Macros run as simulated key taps (press + release) in sequence with your configured delays.
- Macros do not run while a menu/chat screen is open.
- Delay is in milliseconds (ms). Very small delays may behave like ~1 game tick depending on timing.
- This is a client-side utility mod. Use responsibly on multiplayer servers (some servers restrict macro/automation mods).

## Project structure

- `src/main/java/com/tajinder/keycombo/` — mod code
- `src/main/resources/fabric.mod.json` — mod metadata
- `src/main/resources/assets/keycombo/` — icon/lang

## License

MIT (see [LICENSE](LICENSE)).

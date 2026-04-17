# OOP Railway Simulation

**Author:** Afolabi Ifeoluwa Faiza  
**Module:** Object-Oriented Programming  
**University:** Leeds Beckett University

---

## Overview

A Java-based railway simulation built on top of the `OOPrailwaySim` library. Locomotives move around an animated oval track. The application features a fully interactive GUI with click-to-run command buttons, a live notification bar, an on-screen manual, and intelligent error recovery.

---

## Screenshots

### 1. Main Window – Simulation Running
The application launches fullscreen with Loco #1 already running on the oval track. The left panel shows the manual, the right panel shows all command buttons, and the top bar displays live notifications.

![Main Window](screenshots/01_main_window.png)

---

### 2. About Popup
Clicking the **About** button opens a popup dialog showing the project title, author name, and full feature list.

![About Popup](screenshots/02_about_popup.png)

---

### 3. Train with Carriage Attached
After clicking **Add Carriage**, a carriage is attached to the locomotive and trails behind it on the track. The notification bar confirms: *"Carriage attached to Loco #1 | It will trail behind on the track"*.

![Train with Carriage](screenshots/03_add_carriage.png)

---

### 4. Locomotive Stopped
Clicking **Stop** halts the active locomotive. The notification bar turns red and displays: *"Loco #1 is STOPPED | Press START when ready to move again"*.

![Locomotive Stopped](screenshots/04_stopped.png)

---

## Features

- Animated oval railway track
- Add normal speed locomotives (`Add Loco`)
- Add slower locomotives (`Add Slow Loco`)
- Start and stop locomotives
- Adjust locomotive speed from 1 (slow) to 10 (fast)
- Attach and detach carriages
- Switch between multiple trains using **◀ Prev Train** / **Next Train ▶**
- Live notification bar — colour-coded feedback after every action
- Auto-detection of derailed trains with on-screen warning
- Reset simulation to initial state
- Unstick frozen/stuck trains with one click
- Full restart button — relaunches the app completely fresh
- On-screen manual panel with instructions
- Type commands manually in the yellow text box

---

## Project Structure

```
proj1/
├── OOPrailwaySim.jar       — Library provided by university
├── run.bat                 — Double-click to launch the simulation
├── src/
│   ├── RailwaySim.java     — Main class (extends OOPrailwaySim)
│   ├── NewLoco.java        — Custom locomotive (prints "-" on each move)
│   └── SlowLoco.java       — Slower locomotive (extends NewLoco)
├── bin/                    — Compiled .class files
├── layouts/                — Track layout files
└── screenshots/            — Screenshots for this README
```

---

## How to Run

**Option 1 — Double-click:**
1. Open `C:\Users\Kelvin\Documents\proj1\`
2. Double-click `run.bat`

**Option 2 — Terminal:**
```
cd C:\Users\Kelvin\Documents\proj1
"C:\Users\Kelvin\.antigravity\extensions\redhat.java-1.53.0-win32-x64\jre\21.0.10-win32-x86_64\bin\java.exe" -cp "bin;OOPrailwaySim.jar" RailwaySim
```

---

## Command Buttons (Right Panel)

| Button | Action |
|---|---|
| **About** | Shows project title, author and features |
| **Add Loco** | Adds a normal locomotive at start position |
| **Add Slow Loco** | Adds a slower locomotive at halfway point |
| **Start** | Starts the currently selected locomotive |
| **Stop** | Stops the currently selected locomotive |
| **Speed Up (+1)** | Increases speed of current loco by 1 |
| **Speed Down (-1)** | Decreases speed of current loco by 1 |
| **Add Carriage** | Attaches a carriage to current locomotive |
| **Detach Carriage** | Removes carriage from current locomotive |
| **◀ Prev Train** | Switches control to previous locomotive |
| **Next Train ▶** | Switches control to next locomotive |
| **UNSTICK TRAINS** | Stops all trains and resets — use when stuck |
| **RESET** | Resets simulation to initial state |
| **RESTART APP** | Fully relaunches the application fresh |

---

## Manual Commands (Yellow Text Box)

You can also type commands directly in the yellow box at the bottom and press **Enter**:

| Command | Description |
|---|---|
| `about` | Show about popup |
| `addloco x y` | Add loco at grid position x, y |
| `addslowloco x y` | Add slow loco at grid position x, y |
| `start` | Start active loco |
| `stop` | Stop active loco |
| `speed id value` | Set speed (e.g. `speed 1 8`) |
| `reset` | Reset simulation |

---

## Notification Colour Guide

| Colour | Meaning |
|---|---|
| 🟢 Green | Loco started or added |
| 🔴 Red | Loco stopped or reset |
| 🟠 Orange | Speed changed or warning |
| 🟣 Purple | Carriage attached or detached |
| 🔵 Blue | Info / About |

---

## If Trains Get Stuck

1. Press **UNSTICK TRAINS** (orange button)
2. If still stuck, press **RESET** (red button)
3. If still stuck, press **RESTART APP** (purple button)
4. Avoid running two trains on the oval at different speeds — they will collide

---

## Class Design

### `RailwaySim` (extends `OOPrailwaySim`)
- Main application class
- Implements `processCommand(String)` to handle all text commands
- Overrides `about()` to show a popup dialog
- Overrides `onTick()` to auto-detect derailed locomotives

### `NewLoco` (extends `Locomotive`)
- Custom locomotive class
- Overrides `tick()` — prints a `-` to the console each time it moves

### `SlowLoco` (extends `NewLoco`)
- Inherits from `NewLoco`
- Sets `animationStepPixels` to 2 (half the default speed of 4)

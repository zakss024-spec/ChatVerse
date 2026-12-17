# Third-party notices

## Liquid glass (Backdrop)

The liquid glass rendering engine and tab bar are [Kyant0/AndroidLiquidGlass](https://github.com/Kyant0/AndroidLiquidGlass)
(the `backdrop` library and the `LiquidBottomTabs` demo component), vendored under
`app/src/main/java/com/kyant/backdrop/`.

Copyright 2025 Kyant. Licensed under the Apache License, Version 2.0
(http://www.apache.org/licenses/LICENSE-2.0). Changes: the multiplatform `expect/actual`
declarations were merged into plain Android code, the Kyant `shapes` dependency was replaced by a
small `Capsule()` stand-in, and the tab bar accepts an accent colour and always uses the dark tint.

## Chat bubble tails

[SmartToolFactory/Compose-Bubble](https://github.com/SmartToolFactory/Compose-Bubble) (Apache License 2.0),
vendored under `app/src/main/java/com/smarttoolfactory/bubble/`, draws the tail on chat bubbles.

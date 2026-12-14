# InsetKit

[![CI](https://github.com/thenorthsolo/InsetKit/actions/workflows/ci.yml/badge.svg)](https://github.com/thenorthsolo/InsetKit/actions/workflows/ci.yml)
[![JitPack](https://jitpack.io/v/thenorthsolo/InsetKit.svg)](https://jitpack.io/#thenorthsolo/InsetKit)

Edge-to-edge window insets for Android **View** apps, in one line per view.

Apps that target Android 15 or higher are drawn edge-to-edge: behind the status bar, the navigation bar and the
display cutout. On Android 16 the opt-out is gone, and Google Play now requires app updates to target Android 16. In a
View-based app this usually means toolbars under the status bar, buttons under the navigation bar, and input fields
under the keyboard, because `adjustResize` no longer makes room for it.

InsetKit fixes each view with a short declaration, and keeps the padding and margins it already has:

```kotlin
toolbar.applyInsets { padding(statusBars + displayCutout, Sides.TOP + Sides.HORIZONTAL) }
list.applyInsets { padding(navigationBars, Sides.BOTTOM) }
composer.applyInsets { padding(navigationBars + ime, Sides.BOTTOM) }
```

| Edge-to-edge | Keyboard open | Debug overlay |
|:---:|:---:|:---:|
| <img src="docs/chat.png" width="240" alt="A chat screen drawn behind the status bar and the navigation bar"> | <img src="docs/keyboard.png" width="240" alt="The message box resting on top of the keyboard"> | <img src="docs/debug-overlay.png" width="240" alt="The debug overlay coloring each inset area"> |

## Features

- **Padding or margins, per side.** A side that gets several inset types uses the largest of them, so
  `navigationBars + ime` keeps a view above the navigation bar when the keyboard is closed and above the keyboard
  when it is open.
- **Keeps your values.** Insets are added to the padding and margins the view had before, and applying insets again
  never adds them twice.
- **Follows the keyboard.** Views that use the `ime` inset move with the keyboard frame by frame while it opens and
  closes, instead of jumping.
- **Right-to-left layouts.** `START` and `END` follow the layout direction, even when it is resolved after the insets
  arrive.
- **Debug overlay.** `InsetKit.showDebugOverlay(activity)` colors the status bars, navigation bars, display cutout,
  keyboard and gesture areas, with their sizes, so you can see what covers what.
- **Java-friendly.** Every entry point has a Java form.
- **Small.** One dependency: `androidx.core`.

## Install

InsetKit is published through [JitPack](https://jitpack.io/#thenorthsolo/InsetKit). Add the repository:

```kotlin
// settings.gradle.kts
dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
        maven("https://jitpack.io")
    }
}
```

and the dependency:

```kotlin
// build.gradle.kts
dependencies {
    implementation("com.github.thenorthsolo:InsetKit:v0.1.0")
}
```

It needs `minSdk` 23 or higher.

## Usage

### 1. Draw the activity edge-to-edge

```kotlin
class ChatActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge() // from androidx.activity
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_chat)
        // Optional: on Android 10 and lower, let insets reach every view, as on Android 11 and higher.
        InsetKit.installCompatDispatch(window.decorView)
        ...
    }
}
```

### 2. Apply insets to the views at the edges

```kotlin
// The toolbar background goes behind the status bar; its content stays below it.
toolbar.applyInsets {
    padding(statusBars + displayCutout, Sides.TOP + Sides.HORIZONTAL)
}

// The list scrolls behind the navigation bar, but its last item can scroll above it.
// Set android:clipToPadding="false" on the list for this.
recyclerView.applyInsets {
    padding(navigationBars, Sides.BOTTOM)
}

// A floating button keeps its margin from the navigation bar and the keyboard.
fab.applyInsets {
    margin(navigationBars + ime, Sides.BOTTOM + Sides.END)
}
```

Inside `applyInsets` you can use `statusBars`, `navigationBars`, `captionBar`, `systemBars`, `ime`, `displayCutout`,
`systemGestures`, `mandatorySystemGestures`, `tappableElement` and `safeContent` (system bars and display cutout).
Combine them with `+`. Sides are `START`, `TOP`, `END`, `BOTTOM`, `HORIZONTAL`, `VERTICAL` and `ALL` (the default).

Other options:

```kotlin
view.applyInsets {
    padding(navigationBars + ime, Sides.BOTTOM)
    animateIme = false // Jump to the final position instead of following the keyboard. Default: true.
    consume = true     // Don't pass the applied insets on to the views inside this one. Default: false.
}
```

`applyInsets` returns a handle. `handle.remove()` stops applying insets and restores the view's padding and margins.
Calling `applyInsets` again on the same view replaces the earlier configuration.

### From Java

```java
InsetKit.applyInsets(composer, insets ->
        insets.padding(InsetTypes.navigationBars().plus(InsetTypes.ime()), Sides.BOTTOM));
```

### See the insets

```kotlin
if (BuildConfig.DEBUG) InsetKit.showDebugOverlay(this)
```

### Something custom

`doOnApplyWindowInsets` gives you the insets and the view's original padding, for layouts `applyInsets` doesn't
cover:

```kotlin
val headerHeight = header.layoutParams.height
header.doOnApplyWindowInsets { view, insets, initialPadding ->
    val top = insets.getInsets(WindowInsetsCompat.Type.statusBars()).top
    // Grow the header by the status bar height, and move its content down by the same amount.
    view.updateLayoutParams { height = headerHeight + top }
    view.updatePadding(top = initialPadding.top + top)
    insets
}
```

## Things to know

- `applyInsets` sets the view's `OnApplyWindowInsetsListener`, replacing any listener set on it before.
- InsetKit sets all four padding values of a view that uses `padding()`. To change that view's padding later, call
  `handle.remove()` first, or put the padding on a parent or child view instead.
- `margin()` needs a parent whose layout parameters have margins (all the standard layouts do).
- With `windowSoftInputMode="adjustResize"`, Android 15 and higher no longer resize the window for the keyboard in an
  edge-to-edge activity. Apply the `ime` inset to the views that have to stay above it, as in the examples.

## Sample

The [sample](sample) app is a chat screen with a toolbar, a message list and a message box. The **Show insets**
button turns the debug overlay on and off.

```
./gradlew :sample:installDebug
```

## Tests

```
./gradlew :insetkit:testDebugUnitTest
```

The Robolectric tests run on Android 10 (the compat implementation of per-type insets) and Android 16.

## License

```
Copyright 2026 Syed Muhammad Muhid

Licensed under the Apache License, Version 2.0 (the "License");
you may not use this file except in compliance with the License.
You may obtain a copy of the License at

    http://www.apache.org/licenses/LICENSE-2.0

Unless required by applicable law or agreed to in writing, software
distributed under the License is distributed on an "AS IS" BASIS,
WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
See the License for the specific language governing permissions and
limitations under the License.
```

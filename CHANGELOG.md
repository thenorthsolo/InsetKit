# Changelog

## 0.1.0 (unreleased)

- `View.applyInsets { }` and `InsetKit.applyInsets(view, config)` apply window insets as padding or margins, on top
  of the view's own padding and margins.
- Start and end sides follow the layout direction, including when it is resolved after the insets arrive.
- Views with the keyboard (`ime`) inset follow the keyboard frame by frame while it opens and closes.
- `consume` stops the applied insets from reaching the views inside.
- `InsetsHandle.remove()` restores the original padding and margins.
- `InsetKit.showDebugOverlay(activity)` draws every inset type on screen.
- `InsetKit.installCompatDispatch(root)`, `View.doOnApplyWindowInsets` and `View.requestApplyInsetsWhenAttached`.

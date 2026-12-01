# Appearance

The appearance of SDK screens is set with `IaSdkConfiguration.uiConfiguration`, which you pass to `initialize`. This
way all adjustments are applied before the prerequisites run or any SDK screen is shown.

```dart
await IaSdk.instance.initialize(
  config: IaSdkConfiguration(
    accessKey: 'ENTER YOUR API KEY HERE',
    clientId: 'ENTER YOUR CLIENT ID HERE',
    serverEnvironment: IaSdkConfigurationServerEnvironment.production,
    shouldFetchThemeFromRemote: false, // See Remote Theme below.
    uiConfiguration: const IaUIConfiguration(
      // Appearance options described below.
    ),
  ),
);
```

## Navigation Bar Appearance

The Navigation Bar used throughout SDKs generates colors based on the Primary Color set on BEP. You can override these
colors using the header configuration like so:

```dart
const IaUIConfiguration(
  header: IaHeaderConfiguration(
    primaryColor: Colors.blue,
    secondaryColor: Colors.green,
  ),
)
```

The secondary color corresponds to the color of the custom graphic in the background of the Navigation Bar. You can
remove the custom graphic by doing the following:

```dart
const IaUIConfiguration(
  header: IaHeaderConfiguration(
    style: IaHeaderStyle.monotone, // default is duotone
  ),
)
```

## Primary & Secondary Buttons Appearance

You can adjust the appearance of Primary and Secondary Buttons by setting custom background, text and border colors,
border radius and border width, as well as customize their appearance when they are disabled. Here is an example of how
you can adjust the appearance of the Primary Button:

```dart
const IaUIConfiguration(
  primaryButton: IaPrimaryButtonConfiguration(
    backgroundColor: Color(0xFF990000),
    backgroundDisabledColor: Colors.grey,
    textColor: Color(0xFFEEEEEE),
    textDisabledColor: Colors.black,
    borderColor: Color(0xFFBBBBBB),
    borderDisabledColor: Colors.black,
    borderWidth: 4,
    borderRadius: 0,
  ),
)
```

The Secondary Button has the same properties as the Primary Button. To adjust its appearance, use `secondaryButton`
with `IaSecondaryButtonConfiguration` instead.

## Mascot Illustrations

SDK screens show the Pharmi mascot illustrations. If your app shouldn't carry Ihre Apotheken character branding (e.g. a
white-label app), you can hide them. The surrounding layout collapses, so no empty space is left behind:

```dart
const IaUIConfiguration(
  shouldShowMascotIllustrations: false,
)
```

## Remote Theme

The theme of SDK screens can be loaded remotely, with `IaSdkConfiguration.shouldFetchThemeFromRemote`. When it's set
to `true` (the default), `initialize` fetches the whole color palette and the fonts configured for your API key, so the
SDK screens match your brand without any code changes. Set it to `false` to use only the SDK's local theme and your
`uiConfiguration`.

```dart
IaSdkConfiguration(
  // ...
  shouldFetchThemeFromRemote: true,
)
```

## iOS specific

### Liquid Glass

IA SDKs support Liquid Glass, starting from iOS 26.0, and use it by default.

If your app runs in compatibility mode (`UIDesignRequiresCompatibility` set to `true` in `ios/Runner/Info.plist`, see
[Liquid Glass](https://github.com/ihreapotheken/IA-SDK-iOS/blob/main/Docs/iOSProjectSetup.md#4-liquid-glass) in the iOS
Project Setup guide), set `supportsLiquidGlass` to `false`:

```dart
const IaUIConfiguration(
  supportsLiquidGlass: false,
)
```

**Note**: If your app runs in compatibility mode and you do not set `supportsLiquidGlass` to `false`, there will be
some visual artifacts. Once you build with Xcode 27 or later, remove `UIDesignRequiresCompatibility` from
`ios/Runner/Info.plist` and keep `supportsLiquidGlass` at its default value `true`, because iOS 27 ignores the key for
those apps and always uses Liquid Glass.

### Bouncy ScrollViews

SDK screens use scroll views which have `bounces` enabled by default. If you wish to disable the native
bouncing of scroll views, add the following to your `ios/Runner/AppDelegate.swift` before any SDK screen is shown:

```swift
UIScrollView.appearance().bounces = false
```

**Note**: This method is not recommended as it will disable bouncing for all native scroll views inside your app,
which might be unwanted behaviour.

### Color Palette

You can set the SDK-wide color palette after `initialize`. SDK screens shown afterwards use it, CardLink included:

```dart
await IaSdk.instance.setColorPalette(
  const IaColorPalette(
    primary: Color(0xFF2E7D32),
    button: Color(0xFF2E7D32),
    link: Color(0xFF2E7D32),
    bottomNavigation: Color(0xFF2E7D32),
  ),
);
```

The palette replaces the current one as a whole: colors you don't set use the SDK defaults. Set it after `initialize`,
because the [remote theme](#remote-theme) fetched while the SDK initializes replaces it.

### Changing Mascot Illustrations later

You can change `shouldShowMascotIllustrations` after `initialize` with:

```dart
await IaSdk.instance.setShouldShowMascotIllustrations(shouldShowMascotIllustrations: false);
```

Screens shown after the call use the new value.

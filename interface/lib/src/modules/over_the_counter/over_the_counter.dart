part of '../../common/_interface.dart';

/// Method and property definitions for the ia.de AppSDK Over-the-Counter service.
///
/// Methods documented as "Only supported on iOS" or "Only supported on Android" throw a
/// [MissingPluginException] on the other platform. Callbacks and streams with such a note never fire there.
///
/// {@category ProductSearchScreen}
/// {@category ProductGrid}
abstract class IaBaseOverTheCounter extends IaBase {
  @override
  IaBaseModule get module {
    return IaBaseModule.overTheCounter;
  }

  /// Launches the product search screen experience on top of the navigation stack.
  ///
  /// [focusesOnAppear] decides whether the search field is focused when the screen opens, `null` keeps the SDK default.
  /// On Android `true` opens the SDK's focused search entry point, `false` and `null` the regular search screen.
  ///
  Future<void> launchProductSearchRoute({
    bool? focusesOnAppear,
  });

  /// Clears the cached products of product grids, so they're loaded again the next time they're shown.
  ///
  /// Note: Only supported on iOS.
  ///
  Future<void> clearProductGridCache();

  /// Shows a product grid with the given products on the SDK start screen, above "Aktuelle Angebote". It has the
  /// same "Mehr laden" and "Alle ansehen" actions as the other product grids there.
  ///
  /// The grid is shown only when at least one pzn is not blank. Pass `null` to remove it. The grid is kept in memory
  /// only, so set it again on every app start. An open start screen updates.
  ///
  /// Note: On Android calls made before `IaSdk.initialize` are ignored.
  ///
  Future<void> setStartScreenCustomProductGrid(IaCustomProductGrid? customProductGrid);
}

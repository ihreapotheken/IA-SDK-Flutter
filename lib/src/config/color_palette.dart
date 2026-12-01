part of '../core.dart';

/// Colors of the SDK-wide color palette, set with [IaSdk.setColorPalette].
///
/// Colors that are `null` use the SDK defaults.
///
/// {@category Appearance}
class IaColorPalette {
  /// Generates an instance of the color palette.
  ///
  const IaColorPalette({
    this.primary,
    this.button,
    this.link,
    this.bottomNavigation,
    this.icon,
    this.screenBackground,
    this.header,
    this.listItemDarkBackground,
  });

  /// Primary color.
  ///
  final Color? primary;

  /// Button color.
  ///
  final Color? button;

  /// Text link color.
  ///
  final Color? link;

  /// Bottom navigation color.
  ///
  final Color? bottomNavigation;

  /// Icon color.
  ///
  final Color? icon;

  /// Screen background color.
  ///
  final Color? screenBackground;

  /// Header color.
  ///
  final Color? header;

  /// Background color of dark list items.
  ///
  final Color? listItemDarkBackground;

  /// Serialises the class data to a JSON-compatible format.
  ///
  Map<String, dynamic> toJson() {
    return {
      'primary': primary?.toARGB32(),
      'button': button?.toARGB32(),
      'link': link?.toARGB32(),
      'bottomNavigation': bottomNavigation?.toARGB32(),
      'icon': icon?.toARGB32(),
      'screenBackground': screenBackground?.toARGB32(),
      'header': header?.toARGB32(),
      'listItemDarkBackground': listItemDarkBackground?.toARGB32(),
    };
  }
}

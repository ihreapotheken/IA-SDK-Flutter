part of '_models.dart';

/// A product grid with products chosen by the host app, shown on an SDK screen.
/// See `IaSdk.instance.overTheCounter.setStartScreenCustomProductGrid`.
///
/// Product details (prices, availability) always come from the user's selected pharmacy.
///
/// {@category ProductGrid}
class IaCustomProductGrid {
  /// Constructs an instance of [IaCustomProductGrid].
  ///
  const IaCustomProductGrid({
    required this.title,
    required this.pzns,
  });

  /// Headline shown above the grid, e.g. "Empfohlene Produkte".
  ///
  final String title;

  /// Product identifiers (pzns) of the products, in display order. Blank entries are ignored.
  ///
  final List<String> pzns;

  /// Serialises the class data to a JSON-compatible format.
  ///
  Map<String, dynamic> toJson() {
    return {
      'title': title,
      'pzns': pzns,
    };
  }
}

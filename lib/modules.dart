/// The SDK modules, each a package of its own: `ia_cardlink`, `ia_ordering`, `ia_over_the_counter`, `ia_pharmacy`
/// and `ia_prescription`. An app adds the modules it uses to its pubspec, imports them from their own packages and
/// registers them with `IaSdk.register`.
///
/// This library only exists for the API reference, which lists the modules' classes here: `dart doc` documents the
/// libraries of this package only. Apps don't import it, and the plugin doesn't depend on the modules (they're dev
/// dependencies).
library;

export 'package:ia_cardlink/ia_cardlink.dart';
export 'package:ia_ordering/ia_ordering.dart';
export 'package:ia_over_the_counter/ia_over_the_counter.dart';
export 'package:ia_pharmacy/ia_pharmacy.dart';
export 'package:ia_prescription/ia_prescription.dart';

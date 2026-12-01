part of '../../core.dart';

class _RequestModelSetColorPalette implements IaBaseRequest {
  _RequestModelSetColorPalette({
    required this.palette,
  });

  final IaColorPalette palette;

  @override
  Map<String, dynamic> toSupportedType() {
    return palette.toJson();
  }
}

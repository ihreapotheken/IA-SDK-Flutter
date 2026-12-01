part of '../../impl.dart';

class _RequestModelLaunch implements IaBaseRequest {
  _RequestModelLaunch({
    required this.flowType,
    required this.consentStatus,
    required this.phoneNumber,
    required this.userId,
    required this.finishAction,
    this.canCode,
    this.cardName,
    this.saveCardEnabled,
    this.illustrationColor,
    this.isInvalidXmlDataMocked,
  });

  final IaCardLinkFlowType flowType;
  final IaCardLinkConsentStatus consentStatus;
  final String phoneNumber;
  final String userId;
  final IaCardLinkFinishAction finishAction;
  final String? canCode;
  final String? cardName;
  final bool? saveCardEnabled;
  final IaCardLinkIllustrationColor? illustrationColor;
  final bool? isInvalidXmlDataMocked;

  @override
  Map<String, dynamic> toSupportedType() {
    return {
      'flowType': flowType.rawValue,
      'consentStatus': consentStatus.rawValue,
      'phoneNumber': phoneNumber,
      'userId': userId,
      'finishAction': finishAction.rawValue,
      'canCode': canCode,
      'cardName': cardName,
      'saveCardEnabled': saveCardEnabled,
      'illustrationColor': illustrationColor?.rawValue,
      'isInvalidXmlDataMocked': isInvalidXmlDataMocked,
    };
  }
}

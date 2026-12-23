import 'package:appsdk_v2_flutter_plugin/sdk.dart';
import 'package:flutter/foundation.dart';
import 'package:shared_preferences/shared_preferences.dart';

/// Demo settings the SDK reads only when it initializes, switched in the Services tab.
///
/// They're cached with shared_preferences and applied from the next app start, see [load]. Cached values survive app
/// updates until they're reset with [clear].
///
@immutable
class ExampleStartupSettings {
  const ExampleStartupSettings({
    this.serverEnvironment,
    this.shouldShowMascotIllustrations = true,
    this.isImprintHandledByHostApp = false,
    this.isPickupLockerAndCourierShippingEnabled = false,
    this.deliveryQuickFilter = IaSdkApofinderDeliveryQuickFilter.delivery,
    this.isDeliveryQuickFilterPreselected = false,
    this.appStoreId,
    this.playStoreId,
    this.isAnalyticsEnabled,
    this.isCrashReportingEnabled = true,
    this.qaShowTestPharmaciesInApofinder = true,
    this.qaAlwaysRecheckLabTestStatus = false,
    this.qaMockGlobalSearch = false,
    this.qaMockAppointmentBooking = false,
    this.qaFeatures = const {},
  });

  /// The ia.de backend. `null` uses the one the app was built for, see [buildServerEnvironment].
  ///
  final IaSdkConfigurationServerEnvironment? serverEnvironment;

  /// Whether the Pharmi mascot illustrations are rendered. Android reads it only at initialization, while iOS can also
  /// change it at runtime with `setShouldShowMascotIllustrations`.
  ///
  final bool shouldShowMascotIllustrations;

  /// Whether the host app shows the imprint (Android), so the imprint button reports `IaSdkNavigationTarget.imprint`
  /// instead of the SDK opening its own page.
  ///
  final bool isImprintHandledByHostApp;

  /// Whether checkout offers pickup lockers and courier shipping, and Apofinder the "Versand" filter.
  ///
  final bool isPickupLockerAndCourierShippingEnabled;

  /// Apofinder's delivery quick filter. "Versand" needs [isPickupLockerAndCourierShippingEnabled].
  ///
  final IaSdkApofinderDeliveryQuickFilter deliveryQuickFilter;

  /// Whether the delivery quick filter is selected when Apofinder opens.
  ///
  final bool isDeliveryQuickFilterPreselected;

  /// App Store identifier the SDK links to (iOS), for example for update prompts.
  ///
  final String? appStoreId;

  /// Google Play identifier the SDK links to (Android), for example for update prompts.
  ///
  final String? playStoreId;

  /// Whether the SDK tracks analytics events (Android). `null` turns it on outside production.
  ///
  final bool? isAnalyticsEnabled;

  /// Whether the SDK reports its own crashes (Android).
  ///
  final bool isCrashReportingEnabled;

  /// QA option: whether Apofinder also lists test pharmacies. QA options apply only outside production.
  ///
  final bool qaShowTestPharmaciesInApofinder;

  /// QA option: whether every undecided lab test status is re-checked whenever a lab test list opens.
  ///
  final bool qaAlwaysRecheckLabTestStatus;

  /// QA option (Android): mocks the pharmacy's SDK features with Global Search 2.0 on. On iOS use the
  /// `enableGlobalSearch` QA tool.
  ///
  final bool qaMockGlobalSearch;

  /// QA option (Android): mocks the pharmacy's SDK features with appointment booking on.
  ///
  final bool qaMockAppointmentBooking;

  /// QA tools of the iOS SDK.
  ///
  final Set<IaSdkQaFeature> qaFeatures;

  /// The QA configuration of these settings, `null` in production.
  ///
  IaSdkConfigurationQa? get qaConfiguration {
    if (effectiveServerEnvironment == IaSdkConfigurationServerEnvironment.production) return null;
    return IaSdkConfigurationQa(
      showTestPharmaciesInApofinder: qaShowTestPharmaciesInApofinder,
      alwaysRecheckLabTestStatus: qaAlwaysRecheckLabTestStatus,
      features: qaFeatures,
      // Mocking replaces all of the pharmacy's SDK features, the others keep their defaults.
      mockSdkFeatures: qaMockGlobalSearch || qaMockAppointmentBooking
          ? IaSdkQaMockSdkFeatures(
              isGlobalSearchEnabled: qaMockGlobalSearch,
              isAppointmentBookingEnabled: qaMockAppointmentBooking,
            )
          : null,
    );
  }

  /// The backend the app was built for, passed as `--dart-define iaServerEnv=…` by the deploy scripts, which also put
  /// it in the launcher label. Staging without it.
  ///
  static IaSdkConfigurationServerEnvironment get buildServerEnvironment {
    return IaSdkConfigurationServerEnvironment.values.asNameMap()[const String.fromEnvironment('iaServerEnv')] ??
        IaSdkConfigurationServerEnvironment.staging;
  }

  /// [serverEnvironment], or [buildServerEnvironment] when it isn't set.
  ///
  IaSdkConfigurationServerEnvironment get effectiveServerEnvironment => serverEnvironment ?? buildServerEnvironment;

  /// The native SDK branch this build was compiled against, passed as `--dart-define iaNativeBranch=…`
  /// by the "Native SDK from branch" CI deploy. Empty for normal builds against a released SDK.
  ///
  static String get buildNativeBranch => const String.fromEnvironment('iaNativeBranch');

  /// [isAnalyticsEnabled], or on outside production when it isn't set.
  ///
  bool get effectiveIsAnalyticsEnabled {
    return isAnalyticsEnabled ?? effectiveServerEnvironment != IaSdkConfigurationServerEnvironment.production;
  }

  /// Copies the settings with the given values. Nullable settings take a function, so they can be set to `null`.
  ///
  ExampleStartupSettings copyWith({
    ValueGetter<IaSdkConfigurationServerEnvironment?>? serverEnvironment,
    bool? shouldShowMascotIllustrations,
    bool? isImprintHandledByHostApp,
    bool? isPickupLockerAndCourierShippingEnabled,
    IaSdkApofinderDeliveryQuickFilter? deliveryQuickFilter,
    bool? isDeliveryQuickFilterPreselected,
    ValueGetter<String?>? appStoreId,
    ValueGetter<String?>? playStoreId,
    ValueGetter<bool?>? isAnalyticsEnabled,
    bool? isCrashReportingEnabled,
    bool? qaShowTestPharmaciesInApofinder,
    bool? qaAlwaysRecheckLabTestStatus,
    bool? qaMockGlobalSearch,
    bool? qaMockAppointmentBooking,
    Set<IaSdkQaFeature>? qaFeatures,
  }) {
    return ExampleStartupSettings(
      serverEnvironment: serverEnvironment != null ? serverEnvironment() : this.serverEnvironment,
      shouldShowMascotIllustrations: shouldShowMascotIllustrations ?? this.shouldShowMascotIllustrations,
      isImprintHandledByHostApp: isImprintHandledByHostApp ?? this.isImprintHandledByHostApp,
      isPickupLockerAndCourierShippingEnabled: isPickupLockerAndCourierShippingEnabled ?? this.isPickupLockerAndCourierShippingEnabled,
      deliveryQuickFilter: deliveryQuickFilter ?? this.deliveryQuickFilter,
      isDeliveryQuickFilterPreselected: isDeliveryQuickFilterPreselected ?? this.isDeliveryQuickFilterPreselected,
      appStoreId: appStoreId != null ? appStoreId() : this.appStoreId,
      playStoreId: playStoreId != null ? playStoreId() : this.playStoreId,
      isAnalyticsEnabled: isAnalyticsEnabled != null ? isAnalyticsEnabled() : this.isAnalyticsEnabled,
      isCrashReportingEnabled: isCrashReportingEnabled ?? this.isCrashReportingEnabled,
      qaShowTestPharmaciesInApofinder: qaShowTestPharmaciesInApofinder ?? this.qaShowTestPharmaciesInApofinder,
      qaAlwaysRecheckLabTestStatus: qaAlwaysRecheckLabTestStatus ?? this.qaAlwaysRecheckLabTestStatus,
      qaMockGlobalSearch: qaMockGlobalSearch ?? this.qaMockGlobalSearch,
      qaMockAppointmentBooking: qaMockAppointmentBooking ?? this.qaMockAppointmentBooking,
      qaFeatures: qaFeatures ?? this.qaFeatures,
    );
  }

  static const _serverEnvironmentKey = 'serverEnvironment';
  static const _mascotKey = 'showMascotIllustrations';
  static const _hostImprintKey = 'imprintHandledByHostApp';
  static const _pickupLockerKey = 'pickupLockerAndCourierShipping';
  static const _quickFilterKey = 'apofinderQuickFilter';
  static const _quickFilterPreselectedKey = 'apofinderQuickFilterPreselected';
  static const _appStoreIdKey = 'appStoreId';
  static const _playStoreIdKey = 'playStoreId';
  static const _analyticsKey = 'analyticsEnabled';
  static const _crashReportingKey = 'crashReportingEnabled';
  static const _qaTestPharmaciesKey = 'qaShowTestPharmaciesInApofinder';
  static const _qaRecheckLabTestStatusKey = 'qaAlwaysRecheckLabTestStatus';
  static const _qaMockGlobalSearchKey = 'qaMockGlobalSearch';
  static const _qaMockAppointmentBookingKey = 'qaMockAppointmentBooking';
  static const _qaFeaturesKey = 'qaFeatures';

  static const _keys = {
    _serverEnvironmentKey,
    _mascotKey,
    _hostImprintKey,
    _pickupLockerKey,
    _quickFilterKey,
    _quickFilterPreselectedKey,
    _appStoreIdKey,
    _playStoreIdKey,
    _analyticsKey,
    _crashReportingKey,
    _qaTestPharmaciesKey,
    _qaRecheckLabTestStatusKey,
    _qaMockGlobalSearchKey,
    _qaMockAppointmentBookingKey,
    _qaFeaturesKey,
  };

  /// Reads the cached settings. Settings that were never changed keep their defaults.
  ///
  static Future<ExampleStartupSettings> load() async {
    final values = await SharedPreferencesAsync().getAll(allowList: _keys);
    const defaults = ExampleStartupSettings();
    return ExampleStartupSettings(
      serverEnvironment: IaSdkConfigurationServerEnvironment.values.asNameMap()[values[_serverEnvironmentKey]],
      shouldShowMascotIllustrations: values[_mascotKey] as bool? ?? defaults.shouldShowMascotIllustrations,
      isImprintHandledByHostApp: values[_hostImprintKey] as bool? ?? defaults.isImprintHandledByHostApp,
      isPickupLockerAndCourierShippingEnabled: values[_pickupLockerKey] as bool? ?? defaults.isPickupLockerAndCourierShippingEnabled,
      deliveryQuickFilter: IaSdkApofinderDeliveryQuickFilter.values.asNameMap()[values[_quickFilterKey]] ?? defaults.deliveryQuickFilter,
      isDeliveryQuickFilterPreselected: values[_quickFilterPreselectedKey] as bool? ?? defaults.isDeliveryQuickFilterPreselected,
      appStoreId: values[_appStoreIdKey] as String?,
      playStoreId: values[_playStoreIdKey] as String?,
      isAnalyticsEnabled: values[_analyticsKey] as bool?,
      isCrashReportingEnabled: values[_crashReportingKey] as bool? ?? defaults.isCrashReportingEnabled,
      qaShowTestPharmaciesInApofinder: values[_qaTestPharmaciesKey] as bool? ?? defaults.qaShowTestPharmaciesInApofinder,
      qaAlwaysRecheckLabTestStatus: values[_qaRecheckLabTestStatusKey] as bool? ?? defaults.qaAlwaysRecheckLabTestStatus,
      qaMockGlobalSearch: values[_qaMockGlobalSearchKey] as bool? ?? defaults.qaMockGlobalSearch,
      qaMockAppointmentBooking: values[_qaMockAppointmentBookingKey] as bool? ?? defaults.qaMockAppointmentBooking,
      qaFeatures:
          (values[_qaFeaturesKey] as List?)?.map((name) => IaSdkQaFeature.values.asNameMap()[name]).nonNulls.toSet() ?? defaults.qaFeatures,
    );
  }

  /// Caches the settings for the next app start. The running SDK keeps the ones it was initialized with.
  ///
  Future<void> save() async {
    final preferences = SharedPreferencesAsync();
    Future<void> setString(String key, String? value) {
      return value == null ? preferences.remove(key) : preferences.setString(key, value);
    }

    await setString(_serverEnvironmentKey, serverEnvironment?.name);
    await preferences.setBool(_mascotKey, shouldShowMascotIllustrations);
    await preferences.setBool(_hostImprintKey, isImprintHandledByHostApp);
    await preferences.setBool(_pickupLockerKey, isPickupLockerAndCourierShippingEnabled);
    await preferences.setString(_quickFilterKey, deliveryQuickFilter.name);
    await preferences.setBool(_quickFilterPreselectedKey, isDeliveryQuickFilterPreselected);
    await setString(_appStoreIdKey, appStoreId);
    await setString(_playStoreIdKey, playStoreId);
    final isAnalyticsEnabled = this.isAnalyticsEnabled;
    await (isAnalyticsEnabled == null ? preferences.remove(_analyticsKey) : preferences.setBool(_analyticsKey, isAnalyticsEnabled));
    await preferences.setBool(_crashReportingKey, isCrashReportingEnabled);
    await preferences.setBool(_qaTestPharmaciesKey, qaShowTestPharmaciesInApofinder);
    await preferences.setBool(_qaRecheckLabTestStatusKey, qaAlwaysRecheckLabTestStatus);
    await preferences.setBool(_qaMockGlobalSearchKey, qaMockGlobalSearch);
    await preferences.setBool(_qaMockAppointmentBookingKey, qaMockAppointmentBooking);
    await preferences.setStringList(_qaFeaturesKey, [for (final feature in qaFeatures) feature.name]);
  }

  /// Removes every cached setting, so the next app start uses the defaults.
  ///
  static Future<void> clear() => SharedPreferencesAsync().clear(allowList: _keys);
}

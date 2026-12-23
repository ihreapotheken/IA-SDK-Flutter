package de.ihreapotheken.appsdk_v2_flutter_plugin.sdk

import android.content.Context
import android.app.Activity
import android.app.Application
import android.os.Bundle
import de.ihreapotheken.sdk.core.api.SdkFeatureProvider
import de.ihreapotheken.sdk.integrations.api.view.IaPrerequisiteActivity
import java.util.concurrent.atomic.AtomicBoolean
import de.ihreapotheken.sdk.apofinder.ApofinderModule
import de.ihreapotheken.sdk.appointments.AppointmentsModule
import de.ihreapotheken.sdk.core.SdkModule
import de.ihreapotheken.sdk.core.api.PresentationMode
import de.ihreapotheken.sdk.core.api.listener.HandlingDecision
import de.ihreapotheken.sdk.core.api.listener.PharmacyConfigListener
import de.ihreapotheken.sdk.core.api.listener.PharmacyConfigResult
import de.ihreapotheken.sdk.core.api.listener.TransferPrescriptionEvent
import de.ihreapotheken.sdk.core.api.listener.TransferPrescriptionListener
import de.ihreapotheken.sdk.core.domain.model.EnvironmentType
import de.ihreapotheken.sdk.core.domain.session.PrerequisiteFlowConfiguration
import de.ihreapotheken.sdk.integrations.api.analytics.ExperimentalIaAnalyticsApi
import de.ihreapotheken.sdk.core.domain.model.sdk.SdkEvent
import de.ihreapotheken.sdk.core.api.listener.SdkEventListener
import de.ihreapotheken.sdk.core.domain.model.prescription.ImagePrescription
import de.ihreapotheken.sdk.core.domain.model.prescription.PdfPrescription
import de.ihreapotheken.sdk.core.domain.model.prescription.PrescriptionInsuranceType
import de.ihreapotheken.sdk.integrations.api.IaSdk
import de.ihreapotheken.sdk.integrations.api.IaSdkApofinderConfiguration
import de.ihreapotheken.sdk.integrations.api.IaSdkConfiguration
import de.ihreapotheken.sdk.integrations.api.IaCustomProductGrid
import de.ihreapotheken.sdk.integrations.api.IaUserAddress
import de.ihreapotheken.sdk.integrations.api.IaUserData
import de.ihreapotheken.sdk.integrations.api.MockBundlePermissionsSettings
import de.ihreapotheken.sdk.integrations.api.MockForceUpdateSettings
import de.ihreapotheken.sdk.integrations.api.MockSdkFeaturesSettings
import de.ihreapotheken.sdk.integrations.api.QaConfiguration
import de.ihreapotheken.sdk.debugviewer.DebugViewerModule
import de.ihreapotheken.sdk.core.ui.theme.IAUIConfiguration
import de.ihreapotheken.sdk.core.ui.theme.IAHeaderConfiguration
import de.ihreapotheken.sdk.core.ui.theme.IAHeaderStyle
import de.ihreapotheken.sdk.core.ui.theme.IAPrimaryButtonConfiguration
import de.ihreapotheken.sdk.core.ui.theme.IASecondaryButtonConfiguration
import androidx.compose.ui.graphics.Color
import de.ihreapotheken.sdk.integrations.api.TransferPrescriptionRequest
import de.ihreapotheken.sdk.integrations.api.view.IaSdkActivity
import de.ihreapotheken.sdk.integrations.api.view.IaScreen
import de.ihreapotheken.sdk.integrations.api.view.SdkNavigationTarget
import io.flutter.plugin.common.MethodCall
import io.flutter.plugin.common.MethodChannel
import kotlinx.coroutines.Dispatchers
import de.ihreapotheken.sdk.integrations.api.InitState
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Flutter client service call handler.
 */
@OptIn(ExperimentalIaAnalyticsApi::class)
internal class IaClientMethods(
    private val bindings: IaClientBindings,
) {
    /**
     * Collection of available method invocation identifiers.
     */
    @Suppress("EnumEntryName")
    enum class FlutterCall {
        /**
         * Register modules.
         */
        register,

        /**
         * Allocates the SDK runtime resources.
         */
        initialize,

        /**
         * Selects a pharmacy by providing an identifier.
         */
        setPharmacyId,

        /**
         * Resets the state of user cart, clearing any added products or prescriptions.
         */
        clearCart,

        /**
         * Forwards the client personal information to the ia.de library for checkout purposes.
         */
        setGuestUserData,

        /**
         * Resets the user data and onboarding status (pharmacy selection, user consents statuses).
         */
        logout,

        /**
         * Places a new [android.app.Activity] object into the navigation stack.
         */
        launchRoute,

        /**
         * Forwards a collection of prescription objects with the ia.de checkout services.
         */
        transferPrescriptions,

        /**
         * Closes any overlaying ia.de screen contents.
         */
        finishAllActivities,

        /**
         * Transfers user data from SDK v1 to the current SDK.
         */
        transferSDKv1UserData,

        /**
         * Returns whether the SDK has been successfully initialized.
         */
        isInitialized,

        /**
         * Deletes the user account from the SDK backend.
         */
        deleteUser,

        /**
         * Returns the current server environment.
         */
        getEnvironment,

        /**
         * Clears cached SDK data.
         */
        cleanCache,

        /**
         * Returns the currently selected pharmacy identifier.
         */
        getPharmacyId,

        /**
         * Returns the current cart details.
         */
        getCartDetails,

        /**
         * Deletes the order history.
         */
        deleteOrderHistory,

        /**
         * Sets the user's billing address used to pre-fill checkout.
         */
        setUserBillingAddress,

        /**
         * Sets the user's delivery address used to pre-fill checkout.
         */
        setUserDeliveryAddress,

        /**
         * Legacy setup required when the host app is the Core app.
         */
        legacySetupAsCoreApp,

        /**
         * Toggles the Pharmi mascot illustrations on an already-initialized SDK. iOS only.
         *
         * [IAUIConfiguration] is an immutable value passed at initialization, so the Android
         * AppSDK has no equivalent of the iOS
         * `IASDK.configuration.uiConfiguration.shouldShowMascotIllustrations`. Configure the
         * mascot through the `uiConfiguration` init option instead, which is honoured on both
         * platforms.
         */
        setShouldShowMascotIllustrations,

        /**
         * Clears the selected pharmacy identifier.
         */
        clearPharmacyId,

        /**
         * Resets the prerequisites state so the prerequisites flow runs again.
         */
        resetPrerequisites,

        /**
         * Clears the cached products of product grids. iOS only, the Android AppSDK has no
         * product grid cache API.
         */
        clearProductGridCache,

        /**
         * Shows a product grid with the host app's products on the start screen, or removes it.
         */
        setStartScreenCustomProductGrid,

        /**
         * Resets the accepted legal documents. iOS only.
         */
        resetLegalDisclaimer,

        /**
         * Resets the user's analytics consent answer, so the legal screen asks again.
         */
        resetAnalyticsConsent,

        /**
         * Marks the onboarding as shown or not shown. iOS only.
         */
        setIsOnboardingShown,

        /**
         * Returns whether the user completed the prerequisites flow.
         */
        isPrerequisiteFlowCompleted,

        /**
         * Runs the prerequisites flow and returns its result.
         */
        launchPrerequisiteFlow,

        /**
         * Removes the user's billing address.
         */
        clearUserBillingAddress,

        /**
         * Removes the user's delivery address.
         */
        clearUserDeliveryAddress,

        /**
         * Turns haptic feedback in SDK screens on or off.
         */
        setHapticFeedbackEnabled,

        /**
         * Presents the SDK's log viewer.
         */
        presentLogs,

        /**
         * Writes the SDK's logs to a file and returns its path.
         */
        exportLogs,

        /**
         * Returns the SDK's identifier for the current user. iOS only.
         */
        getUserId,

        /**
         * Turns forwarding of SDK log messages on or off. iOS only, the Android AppSDK doesn't
         * report its log messages.
         */
        setLogMessageForwardingEnabled,

        /**
         * Removes all cached network responses of the SDK. iOS only.
         */
        removeAllCachedResponses,

        /**
         * Stores a pharmacy identifier without validating it. iOS only.
         */
        savePharmacyId,

        /**
         * Changes the camera state of the prescription scanner. iOS only, the Android AppSDK
         * doesn't expose the scanner screen.
         */
        setPrescriptionScannerCameraState,

        /**
         * Returns the current initialization state.
         */
        getInitializationState,
    }

    companion object {
        const val REQUEST_CODE_PREREQUISITES = 7301
    }

    /**
     * Scope for the AppSDK's suspending calls; results are delivered on the main thread, as Flutter requires.
     */
    private val scope = MainScope()

    /**
     * The call of a running prerequisites flow, answered when its activity returns its result.
     */
    private var prerequisiteFlowResult: MethodChannel.Result? = null

    fun dispose() {
        scope.cancel()
        failPrerequisiteFlow()
    }

    /**
     * Answers the running prerequisites flow call with the result of its activity.
     */
    fun onPrerequisiteFlowFinished(isCancelled: Boolean) {
        prerequisiteFlowResult?.success(mapOf("isCancelled" to isCancelled))
        prerequisiteFlowResult = null
    }

    /**
     * Fails the running prerequisites flow call when its result can't arrive anymore, as the Flutter activity or
     * engine is gone.
     */
    fun failPrerequisiteFlow() {
        prerequisiteFlowResult?.error("NO_ACTIVITY", "The Flutter activity closed before the prerequisites flow finished.", null)
        prerequisiteFlowResult = null
    }

    /**
     * Opens the SDK cart for a cart button without a Dart tap handler. The SDK's own button opens it without asking
     * onSdkWillNavigateToTarget, so the plugin asks first, with the SDK's 500 ms limit.
     */
    fun openCartFromCartButton(context: Context) {
        scope.launch {
            val isHandledByHost = withTimeoutOrNull(500) {
                bindings.callbacks.handleNavigationTarget(IaScreen.CartScreen)
            } ?: false
            if (isHandledByHost) return@launch
            IaSdkActivity.start(
                context = bindings.activityContext() ?: context,
                view = IaScreen.CartScreen,
                onBackAction = { bindings.callbacks.handleBackAction() },
                onNavigateToTarget = { target -> bindings.callbacks.handleNavigationTarget(target) },
            )
        }
    }

    /**
     * Replies the generic METHOD_ERROR with an error code per method, like the iOS plugin, for example
     * CLEAR_CART_ERROR.
     */
    private class PerMethodErrorResult(
        private val method: String,
        private val result: MethodChannel.Result,
    ) : MethodChannel.Result by result {
        override fun error(errorCode: String, errorMessage: String?, errorDetails: Any?) {
            result.error(if (errorCode == "METHOD_ERROR") methodErrorCode(method) else errorCode, errorMessage, errorDetails)
        }

        private fun methodErrorCode(method: String): String = when (method) {
            FlutterCall.initialize.name -> "INIT_ERROR"
            FlutterCall.setPharmacyId.name -> "SET_PHARMACY_ERROR"
            FlutterCall.transferPrescriptions.name -> "PRESCRIPTION_TRANSFER_ERROR"
            FlutterCall.transferSDKv1UserData.name -> "TRANSFER_SDK_V1_USER_DATA_ERROR"
            else -> method.replace(Regex("([a-z0-9])([A-Z])"), "\$1_\$2").uppercase() + "_ERROR"
        }
    }

    /**
     * Watches the first SDK screen that opens after it's created, the prescription transfer's, and calls [onClosed]
     * when that screen closes for good. A screen recreated after a configuration change is watched again.
     */
    private class TransferScreenWatcher(
        private val application: Application?,
        private val onClosed: () -> Unit,
    ) : Application.ActivityLifecycleCallbacks {
        private var transferScreen: Activity? = null

        init {
            application?.registerActivityLifecycleCallbacks(this)
        }

        fun stop() {
            application?.unregisterActivityLifecycleCallbacks(this)
            transferScreen = null
        }

        override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) {
            if (transferScreen == null && activity.javaClass.name.startsWith("de.ihreapotheken.sdk.")) {
                transferScreen = activity
            }
        }

        override fun onActivityDestroyed(activity: Activity) {
            if (activity !== transferScreen) return
            transferScreen = null
            if (activity.isFinishing) {
                stop()
                onClosed()
            }
        }

        override fun onActivityStarted(activity: Activity) = Unit
        override fun onActivityResumed(activity: Activity) = Unit
        override fun onActivityPaused(activity: Activity) = Unit
        override fun onActivityStopped(activity: Activity) = Unit
        override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit
    }

    private fun respondSuspending(
        result: MethodChannel.Result,
        block: suspend () -> Any?,
    ) {
        scope.launch {
            try {
                result.success(block())
            } catch (e: Exception) {
                result.error("METHOD_ERROR", e.message, null)
            }
        }
    }

    fun callHandler(
        call: MethodCall,
        channelResult: MethodChannel.Result,
    ) {
        val result = PerMethodErrorResult(call.method, channelResult)
        when (call.method) {
            FlutterCall.register.name -> {
                val args = call.arguments
                if (args !is Map<*, *>) {
                    result.error(
                        "ARG_ERROR",
                        "Arguments for register modules must be of Map type.",
                        null,
                    )
                    return
                }
                val modules = args["modules"] as? ArrayList<*>
                if (modules == null || modules.any { it !is String }) {
                    result.error(
                        "ARG_ERROR",
                        "Missing or invalid argument types. Expected ArrayList<String> value for modules.",
                        null,
                    )
                    return
                }
                val modulesCollection = listOfNotNull(
                    if (modules.contains("apofinder")) ApofinderModule else null,
                    if (modules.contains("appointments")) AppointmentsModule else null,
                ).toTypedArray<SdkModule>()
                IaSdk.register(
                    *modulesCollection,
                )
                result.success(null)
            }

            FlutterCall.initialize.name -> {
                val args = call.arguments
                if (args !is Map<*, *>) {
                    result.error(
                        "ARG_ERROR",
                        "Arguments for initIaSdk must be of Map type.",
                        null,
                    )
                    return
                }
                val accessKey = args["accessKey"] as? String
                val clientId = args["clientId"] as? String
                val serverEnvString = args["serverEnvironment"] as? String
                if (accessKey == null || clientId == null || serverEnvString == null) {
                    result.error(
                        "ARG_ERROR",
                        "Missing or invalid argument types. Expected String values for accessKey, clientId, and serverEnvironment.",
                        null,
                    )
                    return
                }
                val serverEnv = when (serverEnvString) {
                    "development" -> {
                        EnvironmentType.DEV
                    }
                    "staging" -> {
                        EnvironmentType.STAGING
                    }
                    "production" -> {
                        EnvironmentType.PROD
                    }
                    else -> {
                        EnvironmentType.STAGING
                    }
                }
                val shouldFetchThemeFromRemote = args["shouldFetchThemeFromRemote"] == true
                val initializationOptions = args["initialization"] as? Map<*, *>
                val channelId = (initializationOptions?.get("channelId") as? Number)?.toInt()
                val shouldShowIndicator = initializationOptions?.get("shouldShowIndicator") == true
                val prerequisites = initializationOptions?.get("prerequisites") as? Map<*, *>
                val shouldRunLegal = prerequisites?.get("runLegalIfNeeded") == true
                val shouldRunOnboarding = prerequisites?.get("runOnboardingIfNeeded") == true
                val shouldRunApofinder = prerequisites?.get("runApofinderIfNeeded") != false
                val uiConfiguration = parseUIConfiguration(args["uiConfiguration"] as? Map<*, *>)
                val footer = args["footer"] as? Map<*, *>
                val isPickupLockerAndCourierShippingEnabled = args["isPickupLockerAndCourierShippingEnabled"] as? Boolean ?: false
                val defaultConfiguration = IaSdkConfiguration()
                val isAnalyticsEnabled = args["isAnalyticsEnabled"] as? Boolean ?: defaultConfiguration.analyticsEnabled
                val isHapticFeedbackEnabled = args["isHapticFeedbackEnabled"] as? Boolean ?: true
                val isCrashReportingEnabled =
                    args["isCrashReportingEnabled"] as? Boolean ?: defaultConfiguration.crashReportingEnabled
                val playStoreId = args["playStoreId"] as? String
                val qaConfiguration = args["qaConfiguration"] as? Map<*, *>
                if (qaConfiguration != null) {
                    val parsedQaConfiguration = try {
                        parseQaConfiguration(qaConfiguration)
                    } catch (e: IllegalArgumentException) {
                        result.error("ARG_ERROR", e.message, null)
                        return
                    }
                    IaSdk.setQaConfiguration(parsedQaConfiguration)
                }
                val isCardLinkSaveCardEnabled = (args["cardLink"] as? Map<*, *>)?.get("isSaveCardEnabled") as? Boolean ?: false
                // A set imprint listener replaces the SDK's own imprint page, so it's only set when the host handles it.
                if (footer?.get("isImprintHandledByHostApp") == true) {
                    bindings.sdkModule.setImpressumClickListener(bindings.callbacks)
                }
                bindings.sdkModule.setAnalyticsListener(bindings.callbacks)
                val hasReplied = AtomicBoolean(false)
                bindings.sdkModule.init(
                    context = bindings.applicationContext,
                    apiKey = accessKey,
                    clientId = clientId,
                    configuration = IaSdkConfiguration(
                        shouldFetchThemeFromRemote = shouldFetchThemeFromRemote,
                        prerequisiteFlowConfiguration = PrerequisiteFlowConfiguration(
                            shouldRunLegal = shouldRunLegal,
                            shouldRunOnboarding = shouldRunOnboarding,
                        ).apply {
                            setSkipApofinderInPrerequisites(!shouldRunApofinder)
                        },
                        channelId = channelId,
                        shouldShowIndicator = shouldShowIndicator,
                        uiConfiguration = uiConfiguration,
                        isPickupLockerAndCourierShippingEnabled = isPickupLockerAndCourierShippingEnabled,
                        analyticsEnabled = isAnalyticsEnabled,
                        hapticFeedbackEnabled = isHapticFeedbackEnabled,
                        playStoreId = playStoreId,
                        isSaveCardEnabled = isCardLinkSaveCardEnabled,
                        crashReportingEnabled = isCrashReportingEnabled,
                        apofinderConfiguration = parseApofinderConfiguration(args["apofinder"] as? Map<*, *>),
                    ),
                    environmentType = serverEnv,
                    sdkEventListener = SdkEventListener { event ->
                        // The listener keeps receiving SDK events after initialization, but Flutter
                        // accepts only one reply per call.
                        if (event is SdkEvent.InitStatus.InitializationCompleted) {
                            attachSdkListeners()
                            if (!hasReplied.getAndSet(true)) {
                                result.success(null)
                            }
                        } else if (event is SdkEvent.InitStatus.AlreadyInitialized) {
                            // The SDK sends this whenever it isn't uninitialized: it may still be initializing, have
                            // failed, or outlive a recreated Flutter engine whose new callbacks need attaching.
                            scope.launch {
                                val state = IaSdk.initState.first { it == InitState.INITIALIZED || it == InitState.ERROR }
                                if (state == InitState.INITIALIZED) {
                                    attachSdkListeners()
                                    if (!hasReplied.getAndSet(true)) {
                                        result.success(null)
                                    }
                                } else if (!hasReplied.getAndSet(true)) {
                                    result.error(
                                        "INIT_ERROR",
                                        "An earlier initialization failed, and the Android SDK doesn't initialize again.",
                                        null,
                                    )
                                }
                            }
                        } else if (event is SdkEvent.InitError) {
                            if (!hasReplied.getAndSet(true)) {
                                result.error(
                                    "INIT_ERROR",
                                    event.message,
                                    null,
                                )
                            }
                        }
                    }
                )
            }

            FlutterCall.setPharmacyId.name -> {
                val args = call.arguments
                if (args !is Map<*, *>) {
                    result.error(
                        "ARG_ERROR",
                        "Arguments for setPharmacyId must be of Map type.",
                        null,
                    )
                    return
                }
                val pharmacyId = (args["pharmacyId"] as? String)?.trim()
                if (pharmacyId?.toIntOrNull() == null) {
                    result.error(
                        "ARG_ERROR",
                        "Missing or invalid pharmacyId. Expected a numeric String value for pharmacyId.",
                        null,
                    )
                    return
                }

                if (!requireInitialized(result)) return
                bindings.sdkModule.pharmacy.setPharmacyId(
                    pharmacyId,
                    object : PharmacyConfigListener {
                        override fun onPharmacyConfigResult(pharmacyConfigResult: PharmacyConfigResult) {
                            if (pharmacyConfigResult is PharmacyConfigResult.NotInitialized
                                || pharmacyConfigResult is PharmacyConfigResult.ValidationFailed) {
                                result.error(
                                    "METHOD_ERROR",
                                    "Setting pharmacy ID failed: ${pharmacyConfigResult::class.simpleName}",
                                    null
                                )
                            } else {
                                result.success(null)
                            }
                        }
                    }
                )
            }

            FlutterCall.setStartScreenCustomProductGrid.name -> {
                val args = call.arguments as? Map<*, *>
                val grid = args?.get("customProductGrid")
                val customProductGrid = when (grid) {
                    null -> null
                    is Map<*, *> -> {
                        val title = grid["title"] as? String
                        val pzns = (grid["pzns"] as? List<*>)?.filterIsInstance<String>()
                        if (title == null || pzns == null) {
                            result.error(
                                "ARG_ERROR",
                                "Invalid customProductGrid. Expected a String title and a List<String> pzns.",
                                null,
                            )
                            return
                        }
                        IaCustomProductGrid(title = title, pzns = pzns)
                    }
                    else -> {
                        result.error(
                            "ARG_ERROR",
                            "Invalid customProductGrid. Expected a Map or null.",
                            null,
                        )
                        return
                    }
                }
                // The SDK ignores calls made before init, as documented on the Dart side.
                bindings.sdkModule.otc.setStartScreenCustomProductGrid(customProductGrid)
                result.success(null)
            }

            FlutterCall.clearCart.name -> {
                if (!requireInitialized(result)) return
                val success = bindings.sdkModule.ordering.deleteCart()
                if (success) {
                    bindings.callbacks.reportEmptyCart()
                    result.success(null)
                } else {
                    result.error(
                        "METHOD_ERROR",
                        "Failed to clear cart data.",
                        null
                    )
                }
            }

            FlutterCall.setGuestUserData.name -> {
                val args = call.arguments
                if (args !is Map<*, *>) {
                    result.error(
                        "ARG_ERROR",
                        "Arguments for setGuestUserData must be of Map type.",
                        null,
                    )
                    return
                }
                val salutation = normalizedSalutation(args["salutation"] as? String ?: "")
                val firstName = args["firstName"] as String
                val lastName = args["lastName"] as String
                val email = args["email"] as String
                val phoneNumberCountryCode = args["phoneNumberCountryCode"] as String?
                val phoneNumberWithoutCountryCode = args["phoneNumberWithoutCountryCode"] as String?
                val userData = IaUserData(
                    salutation = salutation,
                    firstName = firstName,
                    lastName = lastName,
                    email = email,
                    countryCode = if (phoneNumberCountryCode != null) {
                        phoneNumberCountryCode.toIntOrNull() ?: 49
                    } else {
                        null
                    },
                    phoneNumberWithoutCountryCode = phoneNumberWithoutCountryCode,
                )
                if (!requireInitialized(result)) return
                bindings.sdkModule.setUserData(
                    userData
                )
                result.success(null)
            }

            FlutterCall.setUserBillingAddress.name,
            FlutterCall.setUserDeliveryAddress.name -> {
                val args = call.arguments
                if (args !is Map<*, *>) {
                    result.error(
                        "ARG_ERROR",
                        "Arguments for ${call.method} must be of Map type.",
                        null,
                    )
                    return
                }
                val address = parseUserAddress(args)
                if (address == null) {
                    result.error(
                        "ARG_ERROR",
                        "Missing or invalid argument types. Expected String values for firstName, lastName, street, houseNumber, zipCode and city.",
                        null,
                    )
                    return
                }
                if (!requireInitialized(result)) return
                if (call.method == FlutterCall.setUserBillingAddress.name) {
                    bindings.sdkModule.setUserBillingAddress(address)
                } else {
                    bindings.sdkModule.setUserDeliveryAddress(address)
                }
                result.success(null)
            }

            FlutterCall.logout.name -> {
                if (!requireInitialized(result)) return
                val success = bindings.sdkModule.clearAllData()
                if (success) {
                    // Unlike the iOS SDK's, the Android SDK's clearAllData keeps the cart.
                    bindings.sdkModule.ordering.deleteCart()
                    bindings.callbacks.reportEmptyCart()
                    result.success(null)
                } else {
                    result.error(
                        "METHOD_ERROR",
                        "Failed to logout.",
                        null
                    )
                }
            }

            FlutterCall.launchRoute.name -> {
                val args = call.arguments
                if (args !is Map<*, *>) {
                    result.error(
                        "ARG_ERROR",
                        "Arguments for launchRoute must be of Map type.",
                        null,
                    )
                    return
                }
                val viewId = args["viewId"] as? String
                if (viewId == null) {
                    result.error(
                        "ARG_ERROR",
                        "Missing or invalid viewId. Expected String value for viewId.",
                        null,
                    )
                    return
                }
                
                // Convert viewId string to IaScreen
                val entryPoint = when (viewId) {
                    IaScreen.StartScreen::class.simpleName -> IaScreen.StartScreen
                    IaScreen.CartScreen::class.simpleName -> IaScreen.CartScreen
                    // A focused search field is its own entry point on Android.
                    IaScreen.SearchScreen::class.simpleName ->
                        if (args["focusesOnAppear"] == true) IaScreen.SearchInputScreen else IaScreen.SearchScreen
                    IaScreen.PharmacyScreen::class.simpleName -> IaScreen.PharmacyScreen
                    IaScreen.ApofinderScreen::class.simpleName -> IaScreen.ApofinderScreen
                    IaScreen.RedeemPrescription::class.simpleName -> IaScreen.RedeemPrescription
                    "PrescriptionScanner", "EPrescriptionScanner" -> {
                        result.notImplemented()
                        return
                    }
                    else -> {
                        result.error(
                            "ARG_ERROR",
                            "Unknown view identifier: $viewId",
                            null,
                        )
                        return
                    }
                }
                
                // Use the helper function with navigation callback
                // NOTE: Assumes SDK supports: onNavigateToTarget: (suspend (SdkNavigationTarget) -> Boolean)?
                // The lambda automatically becomes suspend because it calls a suspend function
                val activityContext = bindings.activityContext()
                val onNavigateToTarget: suspend (SdkNavigationTarget) -> Boolean = { target ->
                    bindings.callbacks.handleNavigationTarget(target)
                }
                val onBackAction: suspend () -> Boolean = {
                    bindings.callbacks.handleBackAction()
                }
                if (entryPoint == IaScreen.ApofinderScreen) {
                    IaSdkActivity.start(
                        context = activityContext ?: bindings.applicationContext,
                        view = IaScreen.ApofinderScreen,
                        onBackAction = onBackAction,
                        onNavigateToTarget = onNavigateToTarget,
                        onResult = { selection ->
                            bindings.callbacks.onApofinderPharmacySelected(selection.pharmacyId)
                        },
                    )
                } else {
                    IaSdkActivity.start(
                        context = activityContext ?: bindings.applicationContext,
                        view = entryPoint,
                        onBackAction = onBackAction,
                        onNavigateToTarget = onNavigateToTarget,
                    )
                }
                result.success(null)
            }

            FlutterCall.transferPrescriptions.name -> {
                val data = call.arguments
                if (data !is Map<*, *>) {
                    result.error(
                        "ARG_ERROR",
                        "Prescription data must be provided as a Map<*, *> type argument.",
                        null,
                    )
                    return
                }
                val prescriptionImages = data["images"]
                if (prescriptionImages != null && (prescriptionImages !is ArrayList<*> ||
                            prescriptionImages.any { it !is ByteArray })
                ) {
                    result.error(
                        "ARG_ERROR",
                        "Prescription image data must be provided as a List<Uint8List> type argument \"images\".",
                        null,
                    )
                    return
                }
                val prescriptionPdfs = data["pdfs"]
                if (prescriptionPdfs != null && prescriptionPdfs !is ArrayList<*>) {
                    result.error(
                        "ARG_ERROR",
                        "Prescription PDF data must be provided as a List<Map> type argument \"pdfs\".",
                        null,
                    )
                    return
                }
                val prescriptionCodes = data["codes"]
                if (prescriptionCodes != null && (prescriptionCodes !is ArrayList<*> ||
                            prescriptionCodes.any { it !is String })
                ) {
                    result.error(
                        "ARG_ERROR",
                        "Prescription code data must be provided as a List<String> type argument \"codes\".",
                        null,
                    )
                    return
                }
                val activity = bindings.activityContext() as? Activity
                if (activity == null) {
                    result.error("NO_ACTIVITY", "Transferring prescriptions needs an activity.", null)
                    return
                }
                val orderId = data["orderId"] as? String
                // Map PDF entries with insurance type
                @Suppress("UNCHECKED_CAST")
                val pdfPrescriptions = (prescriptionPdfs as? ArrayList<Map<String, Any>>)?.map { pdfMap ->
                    val pdfData = pdfMap["data"] as ByteArray
                    val insuranceTypeStr = pdfMap["insuranceType"] as? String
                    val insuranceType = when (insuranceTypeStr) {
                        "privateInsurance" -> PrescriptionInsuranceType.PRIVATE
                        "publicHealthcare" -> PrescriptionInsuranceType.PUBLIC
                        else -> PrescriptionInsuranceType.PUBLIC
                    }
                    PdfPrescription(insuranceType, pdfData)
                }
                val imagePrescriptions = (prescriptionImages as? ArrayList<ByteArray>)?.map {
                    ImagePrescription(it)
                }
                // Note: CheckoutListener is already set globally in init, but we still need to
                // update orderSignatures for prescription-specific flows
                // The global listener will handle the Flutter callback
                if (!requireInitialized(result)) return
                if (SdkFeatureProvider.orderingFeatureProvider == null) {
                    // The SDK would only show a "not included in your subscription" message and never report back.
                    result.error("METHOD_ERROR", "Ordering isn't available. Is the ordering module registered and entitled?", null)
                    return
                }
                // The listener can report several events, but Flutter accepts only one reply per call.
                val hasReplied = AtomicBoolean(false)
                // Closing the transfer screen during the upload cancels it without a listener event.
                val transferScreenWatcher = TransferScreenWatcher(bindings.applicationContext as? Application) {
                    if (!hasReplied.getAndSet(true)) {
                        result.error("METHOD_ERROR", "The transfer screen was closed before the transfer finished.", null)
                    }
                }
                val presentationMode = if (data["finishAction"] == "showBottomSheet") {
                    PresentationMode.OVERLAY
                } else {
                    PresentationMode.FULL_FLOW
                }
                val isStarted = bindings.sdkModule.ordering.transferPrescriptions(
                    context = activity,
                    transferPrescriptionRequest = TransferPrescriptionRequest(
                        images = imagePrescriptions,
                        pdfs = pdfPrescriptions,
                        codes = prescriptionCodes as? ArrayList<String>,
                        orderId = orderId,
                    ),
                    presentationMode = presentationMode,
                    transferPrescriptionListener = object : TransferPrescriptionListener {
                        override fun onTransferPrescriptionEvent(event: TransferPrescriptionEvent): HandlingDecision {
                            if (event is TransferPrescriptionEvent.Loading && presentationMode == PresentationMode.FULL_FLOW) {
                                // In this mode the SDK reports no success: it opens the cart, which reports the
                                // updated cart.
                                bindings.callbacks.onNextCartChange {
                                    if (!hasReplied.getAndSet(true)) result.success(null)
                                }
                            }
                            if (event is TransferPrescriptionEvent.Success && !hasReplied.getAndSet(true)) {
                                result.success(null)
                            }
                            if (event is TransferPrescriptionEvent.Failed && !hasReplied.getAndSet(true)) {
                                result.error(
                                    "METHOD_ERROR",
                                    event.errorMessage,
                                    null,
                                )
                            }
                            // Closing the confirmation sheet reports success without the cart; the SDK only closes
                            // its screen when that's handled, and opens the cart otherwise.
                            if (event is TransferPrescriptionEvent.Success && !event.navigateToCart) {
                                return HandlingDecision.HANDLED
                            }
                            return HandlingDecision.PERFORM_DEFAULT
                        }
                    },
                )
                // The SDK returns false without calling the listener, for example before it's initialized.
                if (!isStarted) {
                    transferScreenWatcher.stop()
                    if (!hasReplied.getAndSet(true)) {
                        result.error("METHOD_ERROR", "The SDK couldn't start the prescription transfer. Is it initialized?", null)
                    }
                }
            }

            FlutterCall.finishAllActivities.name -> {
                // SDK screens ask onSdkBackAction before closing, which finishAllActivities skips.
                bindings.callbacks.skipBackActionWhileFinishingAll()
                IaSdkActivity.finishAllActivities()
                // The prerequisites activity and the transfer overlay aren't among the SDK's tracked screens.
                (bindings.activityContext() as? Activity)?.finishActivity(REQUEST_CODE_PREREQUISITES)
                bindings.finishOpenSdkScreens()
                result.success(null)
            }

            FlutterCall.transferSDKv1UserData.name -> {
                IaSdk.transferSDKv1UserData(bindings.applicationContext)
                result.success(null)
            }

            FlutterCall.legacySetupAsCoreApp.name -> {
                result.success(null)
            }

            FlutterCall.isInitialized.name -> {
                result.success(bindings.sdkModule.isInitialized())
            }

            FlutterCall.getPharmacyId.name -> {
                if (!requireInitialized(result)) return
                respondSuspending(result) {
                    bindings.sdkModule.pharmacy.getPharmacyId().ifEmpty { null }
                }
            }

            FlutterCall.clearPharmacyId.name -> {
                if (!requireInitialized(result)) return
                respondSuspending(result) {
                    // The SDK empties the cart of the cleared pharmacy too.
                    bindings.sdkModule.pharmacy.clearPharmacyId()
                    bindings.callbacks.reportEmptyCart()
                    null
                }
            }

            FlutterCall.resetPrerequisites.name -> {
                if (!requireInitialized(result)) return
                val success = bindings.sdkModule.resetPrerequisites()
                if (success) {
                    result.success(null)
                } else {
                    result.error(
                        "METHOD_ERROR",
                        "Failed to reset prerequisites.",
                        null
                    )
                }
            }

            FlutterCall.isPrerequisiteFlowCompleted.name -> {
                if (!requireInitialized(result)) return
                respondSuspending(result) {
                    bindings.sdkModule.isPrerequisiteFlowCompleted()
                }
            }

            FlutterCall.launchPrerequisiteFlow.name -> {
                // Before initialization the prerequisites activity would show an empty screen until closed.
                if (!requireInitialized(result)) return
                if (prerequisiteFlowResult != null) {
                    result.error("PREREQUISITE_FLOW_IN_PROGRESS", "The prerequisites flow is already running.", null)
                    return
                }
                scope.launch {
                    try {
                        // With completed prerequisites the activity would only open and close again.
                        if (bindings.sdkModule.isPrerequisiteFlowCompleted()) {
                            result.success(mapOf("isCancelled" to false))
                            return@launch
                        }
                        val activity = bindings.activityContext() as? Activity
                        if (activity == null) {
                            result.error("NO_ACTIVITY", "Launching the prerequisites flow needs an activity.", null)
                            return@launch
                        }
                        prerequisiteFlowResult = result
                        activity.startActivityForResult(
                            IaPrerequisiteActivity.createIntent(activity),
                            REQUEST_CODE_PREREQUISITES,
                        )
                    } catch (e: Exception) {
                        prerequisiteFlowResult = null
                        result.error("METHOD_ERROR", e.message, null)
                    }
                }
            }

            FlutterCall.clearUserBillingAddress.name -> {
                if (!requireInitialized(result)) return
                bindings.sdkModule.setUserBillingAddress(null)
                result.success(null)
            }

            FlutterCall.clearUserDeliveryAddress.name -> {
                if (!requireInitialized(result)) return
                bindings.sdkModule.setUserDeliveryAddress(null)
                result.success(null)
            }

            FlutterCall.resetAnalyticsConsent.name -> {
                if (!requireInitialized(result)) return
                respondSuspending(result) {
                    // Clears the user's analytics answer so the legal screen asks again, matching iOS.
                    bindings.sdkModule.resetAnalyticsConsent()
                    null
                }
            }

            FlutterCall.setHapticFeedbackEnabled.name -> {
                val enabled = (call.arguments as? Map<*, *>)?.get("enabled") as? Boolean
                if (enabled == null) {
                    result.error(
                        "ARG_ERROR",
                        "Missing or invalid enabled. Expected Boolean value for enabled.",
                        null,
                    )
                    return
                }
                if (!requireInitialized(result)) return
                bindings.sdkModule.setHapticFeedbackEnabled(enabled)
                result.success(null)
            }

            FlutterCall.getInitializationState.name -> {
                result.success(IaClientCallbacks.initStateName(IaSdk.initState.value))
            }

            FlutterCall.getEnvironment.name -> {
                result.success(
                    when (EnvironmentType.current()) {
                        EnvironmentType.DEV -> "development"
                        EnvironmentType.STAGING -> "staging"
                        EnvironmentType.PROD -> "production"
                    }
                )
            }

            FlutterCall.presentLogs.name -> {
                if (!requireInitialized(result)) return
                val provider = SdkFeatureProvider.debugViewerFeatureProvider
                if (provider == null) {
                    result.error("METHOD_ERROR", "The SDK log viewer isn't available.", null)
                    return
                }
                provider.openDebugViewer(bindings.activityContext() ?: bindings.applicationContext)
                result.success(null)
            }

            FlutterCall.exportLogs.name -> {
                if (!requireInitialized(result)) return
                respondSuspending(result) {
                    // The SDK writes a file even without logs, and returns null only when exporting failed.
                    withContext(Dispatchers.IO) {
                        DebugViewerModule.exportLogs(bindings.applicationContext)?.absolutePath
                    } ?: throw IllegalStateException("The SDK couldn't export its logs.")
                }
            }

            FlutterCall.deleteUser.name,
            FlutterCall.cleanCache.name,
            FlutterCall.getCartDetails.name,
            FlutterCall.deleteOrderHistory.name,
            FlutterCall.setShouldShowMascotIllustrations.name,
            FlutterCall.clearProductGridCache.name,
            FlutterCall.resetLegalDisclaimer.name,
            FlutterCall.setIsOnboardingShown.name,
            FlutterCall.getUserId.name,
            FlutterCall.savePharmacyId.name,
            FlutterCall.setPrescriptionScannerCameraState.name,
            FlutterCall.setLogMessageForwardingEnabled.name,
            FlutterCall.removeAllCachedResponses.name -> {
                result.notImplemented()
            }

            else -> {
                result.notImplemented()
            }
        }
    }

    /**
     * Maps the case-insensitive salutation values to the labels the AppSDK lists in its
     * salutation picker ("Frau", "Herr", "Divers", "Keine Angabe"). Unknown values are stored as
     * "Keine Angabe", as on iOS.
     */
    private fun normalizedSalutation(salutation: String): String {
        return when (salutation.trim().lowercase()) {
            "herr" -> "Herr"
            "frau" -> "Frau"
            "divers", "diverse" -> "Divers"
            else -> "Keine Angabe"
        }
    }

    private fun parseQaConfiguration(map: Map<*, *>): QaConfiguration {
        val mockSdkFeatures = map["mockSdkFeatures"] as? Map<*, *>
        val mockBundlePermissions = map["mockBundlePermissions"] as? Map<*, *>
        val mockForceUpdate = map["mockForceUpdate"] as? Map<*, *>
        return QaConfiguration(
            mockSdkFeaturesSettings = mockSdkFeatures?.let {
                MockSdkFeaturesSettings(
                    mockEnabled = true,
                    isExpressDeliveryEnabled = it["isExpressDeliveryEnabled"] != false,
                    isOnlinePaymentEnabled = it["isOnlinePaymentEnabled"] != false,
                    isTrackingEnabled = it["isTrackingEnabled"] == true,
                    isCardLinkEnabled = it["isCardLinkEnabled"] != false,
                    isGlobalSearchEnabled = it["isGlobalSearchEnabled"] == true,
                    isAppointmentBookingEnabled = it["isAppointmentBookingEnabled"] == true,
                )
            },
            mockBundlePermissionsSettings = mockBundlePermissions?.let {
                MockBundlePermissionsSettings(
                    mockEnabled = true,
                    enableOtc = it["isOverTheCounterEnabled"] != false,
                    enableOrdering = it["isOrderingEnabled"] != false,
                    enablePharmacy = it["isPharmacyEnabled"] != false,
                    enableRx = it["isPrescriptionEnabled"] != false,
                    enableCardlink = it["isCardLinkEnabled"] != false,
                )
            },
            mockForceUpdateSettings = mockForceUpdate?.let {
                val defaults = MockForceUpdateSettings()
                MockForceUpdateSettings(
                    mockEnabled = true,
                    type = if (it["isHardUpdate"] == true) "HARD" else "SOFT",
                    minimumVersion = it["minimumVersion"] as? String ?: defaults.minimumVersion,
                    message = it["message"] as? String ?: defaults.message,
                    playStoreId = it["playStoreId"] as? String,
                )
            },
            showTestPharmaciesInApofinder = map["showTestPharmaciesInApofinder"] == true,
            maxScrollSpeed = (map["maxScrollSpeed"] as? Number)?.toFloat(),
            apofinderCustomPharmacyId = parseApofinderCustomPharmacyId(map["apofinderCustomPharmacyId"]),
            alwaysRecheckLabTestStatus = map["alwaysRecheckLabTestStatus"] == true,
        )
    }

    /** Dart sends the pharmacy ID as a String, while the SDK takes an Int. */
    private fun parseApofinderCustomPharmacyId(value: Any?): Int? {
        return when (value) {
            null -> null
            is Number -> value.toInt()
            is String -> value.trim().toIntOrNull()
                ?: throw IllegalArgumentException("apofinderCustomPharmacyId must be a numeric pharmacy ID, got \"$value\".")
            else -> throw IllegalArgumentException("apofinderCustomPharmacyId must be a String.")
        }
    }

    private fun parseUserAddress(map: Map<*, *>): IaUserAddress? {
        val firstName = map["firstName"] as? String ?: return null
        val lastName = map["lastName"] as? String ?: return null
        val street = map["street"] as? String ?: return null
        val houseNumber = map["houseNumber"] as? String ?: return null
        val zipCode = map["zipCode"] as? String ?: return null
        val city = map["city"] as? String ?: return null
        val countryCode = (map["phoneNumberCountryCode"] as? Number)?.toInt()
        val phoneNumber = (map["phoneNumberWithoutCountryCode"] as? String)?.takeIf { countryCode != null }
        return IaUserAddress(
            salutation = (map["salutation"] as? String)?.let(::normalizedSalutation) ?: "",
            firstName = firstName,
            lastName = lastName,
            street = street,
            houseNumber = houseNumber,
            zipCode = zipCode,
            city = city,
            phoneNumber = phoneNumber,
            countryCode = if (phoneNumber != null) countryCode else null,
            // The AppSDK labels this field "Firma, c/o, Gebäude oder Zusatzinformation",
            // the counterpart of the iOS `additionalInfo` address line.
            company = map["additionalInfo"] as? String,
        )
    }

    /**
     * Attaches the plugin's listeners to the initialized SDK.
     */
    private fun attachSdkListeners() {
        bindings.sdkModule.ordering.setCartListener(bindings.callbacks)
        bindings.sdkModule.ordering.setCheckoutListener(bindings.callbacks)
        bindings.sdkModule.rx.setRedeemPrescriptionListener(bindings.callbacks)
    }

    /**
     * Replies an error and returns `false` when the SDK isn't initialized. Before its initialization the
     * SDK silently ignores these calls, or answers them with defaults, so they'd otherwise seem to succeed.
     */
    private fun requireInitialized(result: MethodChannel.Result): Boolean {
        if (bindings.sdkModule.isInitialized()) return true
        result.error("SDK_NOT_INITIALIZED", "Call initialize first; the SDK can't handle this call before it's initialized.", null)
        return false
    }

    /**
     * Dart sends colors as ARGB ints. `Color(Long)` is Compose's ARGB factory, unlike the
     * `Color(ULong)` constructor, which expects Compose's packed color value.
     */
    private fun argbColor(argb: Long): Color = Color(argb)

    private fun parseUIConfiguration(map: Map<*, *>?): IAUIConfiguration {
        if (map == null) return IAUIConfiguration()

        val headerMap = map["header"] as? Map<*, *>
        val primaryMap = map["primaryButton"] as? Map<*, *>
        val secondaryMap = map["secondaryButton"] as? Map<*, *>

        // Absent or non-Boolean value keeps the SDK default (mascot shown), so older
        // Dart callers that predate this key behave exactly as before.
        val shouldShowMascotIllustrations = map["shouldShowMascotIllustrations"] as? Boolean

        return IAUIConfiguration(
            header = parseHeaderConfiguration(headerMap),
            primaryButton = parsePrimaryButtonConfiguration(primaryMap),
            secondaryButton = parseSecondaryButtonConfiguration(secondaryMap),
            shouldShowMascotIllustrations = shouldShowMascotIllustrations ?: true,
        )
    }

    private fun parseApofinderConfiguration(map: Map<*, *>?): IaSdkApofinderConfiguration {
        if (map == null) return IaSdkApofinderConfiguration()
        return IaSdkApofinderConfiguration(
            deliveryQuickFilter = if (map["deliveryQuickFilter"] == "courierShipping") {
                IaSdkApofinderConfiguration.DeliveryQuickFilter.COURIER_SHIPPING
            } else {
                IaSdkApofinderConfiguration.DeliveryQuickFilter.DELIVERY
            },
            isDeliveryQuickFilterPreselected = map["isDeliveryQuickFilterPreselected"] == true,
        )
    }

    private fun parseHeaderConfiguration(map: Map<*, *>?): IAHeaderConfiguration {
        if (map == null) return IAHeaderConfiguration()
        return IAHeaderConfiguration(
            style = if (map["style"] == "monotone") IAHeaderStyle.MONOTONE else IAHeaderStyle.DUOTONE,
            primaryColor = (map["primaryColor"] as? Number)?.toLong()?.let(::argbColor),
            secondaryColor = (map["secondaryColor"] as? Number)?.toLong()?.let(::argbColor),
        )
    }

    private fun parsePrimaryButtonConfiguration(map: Map<*, *>?): IAPrimaryButtonConfiguration {
        if (map == null) return IAPrimaryButtonConfiguration()
        return IAPrimaryButtonConfiguration(
            backgroundColor = (map["backgroundColor"] as? Number)?.toLong()?.let(::argbColor),
            backgroundDisabledColor = (map["backgroundDisabledColor"] as? Number)?.toLong()?.let(::argbColor),
            textColor = (map["textColor"] as? Number)?.toLong()?.let(::argbColor),
            textDisabledColor = (map["textDisabledColor"] as? Number)?.toLong()?.let(::argbColor),
            borderColor = (map["borderColor"] as? Number)?.toLong()?.let(::argbColor),
            borderDisabledColor = (map["borderDisabledColor"] as? Number)?.toLong()?.let(::argbColor),
            borderWidth = (map["borderWidth"] as? Number)?.toFloat(),
            borderRadius = (map["borderRadius"] as? Number)?.toFloat(),
        )
    }

    private fun parseSecondaryButtonConfiguration(map: Map<*, *>?): IASecondaryButtonConfiguration {
        if (map == null) return IASecondaryButtonConfiguration()
        return IASecondaryButtonConfiguration(
            backgroundColor = (map["backgroundColor"] as? Number)?.toLong()?.let(::argbColor),
            backgroundDisabledColor = (map["backgroundDisabledColor"] as? Number)?.toLong()?.let(::argbColor),
            textColor = (map["textColor"] as? Number)?.toLong()?.let(::argbColor),
            textDisabledColor = (map["textDisabledColor"] as? Number)?.toLong()?.let(::argbColor),
            borderColor = (map["borderColor"] as? Number)?.toLong()?.let(::argbColor),
            borderDisabledColor = (map["borderDisabledColor"] as? Number)?.toLong()?.let(::argbColor),
            borderWidth = (map["borderWidth"] as? Number)?.toFloat(),
            borderRadius = (map["borderRadius"] as? Number)?.toFloat(),
        )
    }
}

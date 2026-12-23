import Foundation
import IACore
import IAIntegrations

@MainActor
final class IAOverTheCounterWrapper {
    private let argumentDecoder = IaArgumentDecoder()

    func clearProductGridCache() async throws -> Any? {
        let overTheCounter = try IASDK.overTheCounter
        await overTheCounter.clearProductGridCache()
        return nil
    }

    func setStartScreenCustomProductGrid(arguments: Any) throws -> Any? {
        let arguments = try argumentDecoder.decode(IaSetStartScreenCustomProductGridArguments.self, from: arguments)
        let overTheCounter = try IASDK.overTheCounter
        overTheCounter.setStartScreenCustomProductGrid(arguments.mapped)
        return nil
    }
}

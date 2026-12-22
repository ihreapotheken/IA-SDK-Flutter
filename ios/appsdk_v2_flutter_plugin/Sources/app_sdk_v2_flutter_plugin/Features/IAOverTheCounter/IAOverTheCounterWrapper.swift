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

    func setStartScreenCustomProductGrid(arguments: Any?) throws -> Any? {
        let args = arguments as? [String: Any] ?? [:]
        var customProductGrid: IACustomProductGrid?
        if let grid = args["customProductGrid"] as? [String: Any] {
            guard let title = grid["title"] as? String, let pzns = grid["pzns"] as? [String] else {
                throw IaArgumentError.decodingArgumentFailed(
                    description: "Invalid customProductGrid. Expected a String title and a List<String> pzns."
                )
            }
            customProductGrid = IACustomProductGrid(title: title, pzns: pzns)
        }
        let overTheCounter = try IASDK.overTheCounter
        overTheCounter.setStartScreenCustomProductGrid(customProductGrid)
        return nil
    }
}

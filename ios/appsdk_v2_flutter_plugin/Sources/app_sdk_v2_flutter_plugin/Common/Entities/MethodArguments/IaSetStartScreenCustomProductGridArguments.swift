import Foundation
import IACore

/// Arguments for setting the custom product grid of the start screen.
struct IaSetStartScreenCustomProductGridArguments: Decodable {
    /// The grid to show, `nil` removes it.
    let customProductGrid: CustomProductGrid?

    struct CustomProductGrid: Decodable {
        /// Headline shown above the grid.
        let title: String

        /// Product identifiers (pzns) of the products, in display order.
        let pzns: [String]
    }

    var mapped: IACustomProductGrid? {
        customProductGrid.map { IACustomProductGrid(title: $0.title, pzns: $0.pzns) }
    }
}

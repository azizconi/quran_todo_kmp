import SwiftUI

/// A screen's model made on its first use, not every time the (value type) view is initialised: `@State private var model = XModel()`
/// builds a throwaway model, and with it a throwaway Kotlin view model, on every parent update. Use `@LazyModel private var model = XModel()`.
@propertyWrapper
struct LazyModel<Model: AnyObject>: DynamicProperty {
    @State private var box = LazyModelBox<Model>()
    private let make: () -> Model

    init(wrappedValue make: @autoclosure @escaping () -> Model) { self.make = make }

    var wrappedValue: Model {
        if let made = box.value { return made }
        let made = make()
        box.value = made
        return made
    }
}

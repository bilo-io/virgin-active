import SwiftUI
import Shared

@main
struct iOSApp: App {
    init() {
        let baseUrl = Bundle.main.object(forInfoDictionaryKey: "API_BASE_URL") as? String
        KoinIosKt.doInitKoinIos(apiBaseUrl: baseUrl)
    }

    var body: some Scene {
        WindowGroup {
            ContentView()
        }
    }
}

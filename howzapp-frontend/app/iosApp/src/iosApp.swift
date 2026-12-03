import KotlinModules
import SwiftUI

struct ComposeView: UIViewControllerRepresentable {
    func makeUIViewController(context: Context) -> some UIViewController {
        ViewControllerKt.ViewController()
    }
    func updateUIViewController(_ uiViewController: UIViewControllerType, context: Context) {}
}

struct ContentView: View {
    var body: some View {
        ComposeView().ignoresSafeArea()
    }
}

@main
struct iosApp: App {
    init() {
        // Koin must be running before the first Compose screen resolves anything.
        KoinStarterKt.startHowzappKoin()
    }

    var body: some Scene {
        WindowGroup {
            ContentView()
        }
    }
}

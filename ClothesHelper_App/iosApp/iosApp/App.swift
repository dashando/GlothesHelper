import SwiftUI
import ClothesHelper

@main
struct ClothesHelperApp: App {
    var body: some Scene {
        WindowGroup {
            SharedView().ignoresSafeArea(.keyboard)
        }
    }
}

struct SharedView: UIViewControllerRepresentable {
    func makeUIViewController(context: Context) -> UIViewController {
        IosPlatformKt.MainViewController()
    }

    func updateUIViewController(_ uiViewController: UIViewController, context: Context) {
    }
}

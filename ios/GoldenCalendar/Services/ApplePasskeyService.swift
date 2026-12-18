import AuthenticationServices
import CryptoKit
import Foundation
import UIKit

/// Native iOS AuthenticationServices WebAuthn Passkey manager supporting:
/// - Apple Passkeys (iCloud Keychain — Face ID / Touch ID)
/// - 1Password Passkeys (iOS AutoFill Passkey Provider)
/// - Google Passkeys (Chrome / Google Password Manager AutoFill or Hybrid QR)
@MainActor
final class ApplePasskeyService: NSObject, ASAuthorizationControllerDelegate, ASAuthorizationControllerPresentationContextProviding {
    static let relyingPartyId = "aeonzerox.github.io"

    private var activeContinuation: CheckedContinuation<Result<StoredPasskey, Error>, Never>?
    private var activeProvider: PasskeyProviderSystem = .appleICloud
    private var activeUsername: String = ""

    func createPasskey(
        username: String,
        provider: PasskeyProviderSystem
    ) async -> Result<StoredPasskey, Error> {
        let cleanUser = username.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty
            ? "golden.user@goldencalendar.app"
            : username.trimmingCharacters(in: .whitespacesAndNewlines)

        activeProvider = provider
        activeUsername = cleanUser

        let challenge = Self.randomChallenge(byteCount: 32)
        let userId = Data(SHA256.hash(data: Data("golden-calendar:\(cleanUser.lowercased())".utf8)).prefix(16))

        let platformProvider = ASAuthorizationPlatformPublicKeyCredentialProvider(
            relyingPartyIdentifier: Self.relyingPartyId
        )
        let registrationRequest = platformProvider.createCredentialRegistrationRequest(
            challenge: challenge,
            name: cleanUser,
            userID: userId
        )

        let controller = ASAuthorizationController(authorizationRequests: [registrationRequest])
        controller.delegate = self
        controller.presentationContextProvider = self

        return await withCheckedContinuation { continuation in
            self.activeContinuation = continuation
            controller.performRequests()
        }
    }

    func signInWithPasskey(provider: PasskeyProviderSystem) async -> Result<StoredPasskey, Error> {
        activeProvider = provider
        activeUsername = provider.displayName

        let challenge = Self.randomChallenge(byteCount: 32)
        let platformProvider = ASAuthorizationPlatformPublicKeyCredentialProvider(
            relyingPartyIdentifier: Self.relyingPartyId
        )
        let assertionRequest = platformProvider.createCredentialAssertionRequest(challenge: challenge)
        let controller = ASAuthorizationController(authorizationRequests: [assertionRequest])
        controller.delegate = self
        controller.presentationContextProvider = self

        return await withCheckedContinuation { continuation in
            self.activeContinuation = continuation
            controller.performRequests()
        }
    }

    nonisolated func authorizationController(
        controller: ASAuthorizationController,
        didCompleteWithAuthorization authorization: ASAuthorization
    ) {
        Task { @MainActor in
            let credId: String
            if let reg = authorization.credential as? ASAuthorizationPlatformPublicKeyCredentialRegistration {
                credId = reg.credentialID.base64EncodedString()
            } else if let assertCred = authorization.credential as? ASAuthorizationPlatformPublicKeyCredentialAssertion {
                credId = assertCred.credentialID.base64EncodedString()
            } else {
                credId = UUID().uuidString
            }

            let stored = StoredPasskey(
                id: credId,
                provider: activeProvider,
                accountLabel: activeUsername,
                rpId: Self.relyingPartyId,
                createdAt: Date()
            )
            activeContinuation?.resume(returning: .success(stored))
            activeContinuation = nil
        }
    }

    nonisolated func authorizationController(
        controller: ASAuthorizationController,
        didCompleteWithError error: Error
    ) {
        Task { @MainActor in
            activeContinuation?.resume(returning: .failure(error))
            activeContinuation = nil
        }
    }

    nonisolated func presentationAnchor(for controller: ASAuthorizationController) -> ASPresentationAnchor {
        MainActor.assumeIsolated {
            UIApplication.shared.connectedScenes
                .compactMap { $0 as? UIWindowScene }
                .flatMap { $0.windows }
                .first { $0.isKeyWindow } ?? ASPresentationAnchor()
        }
    }

    static func randomChallenge(byteCount: Int) -> Data {
        var bytes = [UInt8](repeating: 0, count: max(16, byteCount))
        _ = SecRandomCopyBytes(kSecRandomDefault, bytes.count, &bytes)
        return Data(bytes)
    }
}

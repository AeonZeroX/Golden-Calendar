/**
 * Golden Calendar PWA — W3C WebAuthn Browser Passkey Engine
 * Works natively with Google Passkeys, 1Password Passkeys, and Apple iCloud Keychain (Face ID / Touch ID / Hybrid QR).
 */

export const PASSKEY_PROVIDERS = {
  GOOGLE_PASSKEY: {
    id: 'GOOGLE_PASSKEY',
    displayName: 'Google Passkeys',
    shortBadge: 'Google',
    color: '#4285F4',
    tagline: 'Google Password Manager · syncs automatically across Chrome, Android, Pixel & Googlebook',
    authenticatorAttachment: 'platform',
    hints: ['client-device'],
    firstTimeSteps: [
      'Sign in to Chrome (or Android) with your Google account and make sure a device screen lock / biometric unlock is enabled.',
      'Click "Create Google Passkey" below — your browser will open the native Google Password Manager passkey sheet.',
      'Confirm with Fingerprint, Face Unlock, or device PIN to save your Golden Calendar passkey.',
      'Next time, click "Sign In (Google)" for instant 1-tap passwordless sign-in across Chrome and Android.'
    ]
  },
  ONE_PASSWORD: {
    id: 'ONE_PASSWORD',
    displayName: '1Password Passkeys',
    shortBadge: '1Password',
    color: '#0A2D4D',
    tagline: '1Password Browser Extension & OS Provider · syncs across macOS, iOS, Android, Windows & Linux',
    authenticatorAttachment: undefined,
    hints: ['client-device', 'hybrid'],
    firstTimeSteps: [
      'Install and unlock the 1Password browser extension (Chrome, Safari, Firefox, Edge) or enable 1Password in OS Passkey Settings.',
      'Ensure "Offer to save and sign in with passkeys" is enabled in 1Password Settings → Autofill.',
      'Click "Create 1Password Passkey" below and choose your 1Password vault when the prompt appears.',
      'Click "Sign In (1Password)" anytime to authenticate with Touch ID, Face ID, or your 1Password unlock.'
    ]
  },
  APPLE_ICLOUD_PASSKEY: {
    id: 'APPLE_ICLOUD_PASSKEY',
    displayName: 'Apple Passkeys',
    shortBadge: 'Apple',
    color: '#1D1D1F',
    tagline: 'Apple iCloud Keychain · Face ID / Touch ID on Safari (iPhone, iPad, Mac) or Hybrid QR on any browser',
    authenticatorAttachment: 'cross-platform',
    hints: ['hybrid', 'client-device'],
    firstTimeSteps: [
      'On your iPhone, iPad, or Mac, enable Settings → Passwords → iCloud Passwords & Keychain (and Bluetooth for cross-device QR).',
      'On Safari (iOS/macOS), click "Create Apple Passkey" to save directly with Face ID or Touch ID.',
      'On Chrome/Windows/Android, click "Create Apple Passkey", choose "Use a phone, tablet, or security key", and scan the QR code with your iPhone.',
      'Confirm with Face ID or Touch ID — your Golden Calendar passkey is now synced in Apple Passwords.'
    ]
  }
};

export function randomChallengeBytes(length = 32) {
  const bytes = new Uint8Array(length);
  if (typeof crypto !== 'undefined' && crypto.getRandomValues) {
    crypto.getRandomValues(bytes);
  } else {
    for (let i = 0; i < length; i++) bytes[i] = (i * 37 + 13) % 256;
  }
  return bytes;
}

export function bytesToBase64Url(bytes) {
  let binary = '';
  const arr = bytes instanceof Uint8Array ? bytes : new Uint8Array(bytes);
  for (let i = 0; i < arr.length; i++) binary += String.fromCharCode(arr[i]);
  const b64 = typeof btoa === 'function' ? btoa(binary) : Buffer.from(arr).toString('base64');
  return b64.replace(/\+/g, '-').replace(/\//g, '_').replace(/=+$/g, '');
}

export function resolveRpId(hostname = typeof location !== 'undefined' ? location.hostname : 'aeonzerox.github.io') {
  const clean = String(hostname || '').trim().toLowerCase();
  if (!clean || clean === 'localhost' || clean === '127.0.0.1') return clean || 'localhost';
  return clean;
}

export function buildWebAuthnCreationOptions({
  username,
  displayName,
  providerId = 'GOOGLE_PASSKEY',
  rpId = resolveRpId(),
  isAppleDevice = false
}) {
  const provider = PASSKEY_PROVIDERS[providerId] || PASSKEY_PROVIDERS.GOOGLE_PASSKEY;
  const cleanUser = String(username || 'golden.user@goldencalendar.app').trim();
  const cleanDisplay = String(displayName || cleanUser.split('@')[0] || 'Golden Calendar User').trim();
  const userBytes = new TextEncoder().encode(`golden-calendar:${cleanUser.toLowerCase()}`).slice(0, 32);

  const authenticatorSelection = {
    residentKey: 'required',
    requireResidentKey: true,
    userVerification: 'required'
  };
  if (provider.id === 'APPLE_ICLOUD_PASSKEY' && isAppleDevice) {
    authenticatorSelection.authenticatorAttachment = 'platform';
  } else if (provider.authenticatorAttachment) {
    authenticatorSelection.authenticatorAttachment = provider.authenticatorAttachment;
  }

  return {
    challenge: randomChallengeBytes(32),
    rp: {
      id: rpId,
      name: 'Golden Calendar'
    },
    user: {
      id: userBytes,
      name: cleanUser,
      displayName: cleanDisplay
    },
    pubKeyCredParams: [
      { type: 'public-key', alg: -7 },   // ES256
      { type: 'public-key', alg: -257 }  // RS256
    ],
    timeout: 180000,
    attestation: 'none',
    authenticatorSelection,
    hints: provider.hints
  };
}

export function buildWebAuthnRequestOptions({
  providerId = 'GOOGLE_PASSKEY',
  rpId = resolveRpId(),
  allowedCredentialIds = []
}) {
  const provider = PASSKEY_PROVIDERS[providerId] || PASSKEY_PROVIDERS.GOOGLE_PASSKEY;
  const options = {
    challenge: randomChallengeBytes(32),
    rpId,
    timeout: 180000,
    userVerification: 'required',
    hints: provider.hints
  };
  if (allowedCredentialIds.length > 0) {
    options.allowCredentials = allowedCredentialIds.map((id) => ({
      type: 'public-key',
      id,
      transports: ['internal', 'hybrid']
    }));
  }
  return options;
}

export async function detectWebAuthnCapabilities() {
  const supported = typeof window !== 'undefined' && typeof window.PublicKeyCredential !== 'undefined';
  const secureContext = typeof window !== 'undefined' ? Boolean(window.isSecureContext) : false;
  let platformAvailable = false;
  if (supported && typeof window.PublicKeyCredential.isUserVerifyingPlatformAuthenticatorAvailable === 'function') {
    try {
      platformAvailable = await window.PublicKeyCredential.isUserVerifyingPlatformAuthenticatorAvailable();
    } catch {
      platformAvailable = false;
    }
  }
  const ua = typeof navigator !== 'undefined' ? navigator.userAgent : '';
  const isAppleDevice = /iPhone|iPad|iPod|Macintosh/i.test(ua);
  return {
    supported,
    secureContext,
    platformAvailable,
    isAppleDevice,
    rpId: resolveRpId()
  };
}

export async function createBrowserPasskey({ username, displayName, providerId }) {
  const provider = PASSKEY_PROVIDERS[providerId] || PASSKEY_PROVIDERS.GOOGLE_PASSKEY;
  const caps = await detectWebAuthnCapabilities();
  const publicKey = buildWebAuthnCreationOptions({
    username,
    displayName,
    providerId,
    rpId: caps.rpId,
    isAppleDevice: caps.isAppleDevice
  });

  if (caps.supported && caps.secureContext && navigator.credentials?.create) {
    try {
      const credential = await navigator.credentials.create({ publicKey });
      if (credential) {
        const credId = credential.id || bytesToBase64Url(credential.rawId);
        return {
          ok: true,
          verifiedHardware: true,
          credential: {
            credentialId: credId,
            providerId: provider.id,
            providerLabel: `${provider.displayName} (${username || 'Primary'})`,
            rpId: caps.rpId,
            createdAtLabel: `Verified via ${provider.displayName} (WebAuthn ✓)`
          },
          message: `${provider.displayName} created & verified via WebAuthn ✓`
        };
      }
    } catch (err) {
      if (err?.name === 'NotAllowedError') {
        return { ok: false, cancelled: true, message: `${provider.displayName} prompt was cancelled.` };
      }
      return {
        ok: false,
        message: `${provider.displayName}: ${err?.message || 'WebAuthn requires HTTPS and an enabled passkey provider.'}`
      };
    }
  }

  return {
    ok: false,
    message: `Browser WebAuthn requires HTTPS (or localhost). Open Golden Calendar on https://aeonzerox.github.io/Golden-Calendar/app/ to enroll ${provider.displayName}.`
  };
}

export async function signInBrowserPasskey({ providerId }) {
  const provider = PASSKEY_PROVIDERS[providerId] || PASSKEY_PROVIDERS.GOOGLE_PASSKEY;
  const caps = await detectWebAuthnCapabilities();
  const publicKey = buildWebAuthnRequestOptions({ providerId, rpId: caps.rpId });

  if (caps.supported && caps.secureContext && navigator.credentials?.get) {
    try {
      const assertion = await navigator.credentials.get({ publicKey });
      if (assertion) {
        return {
          ok: true,
          verifiedHardware: true,
          credentialId: assertion.id,
          message: `Signed in via ${provider.displayName} (WebAuthn ✓)`
        };
      }
    } catch (err) {
      if (err?.name === 'NotAllowedError') {
        return { ok: false, cancelled: true, message: `${provider.displayName} sign-in cancelled.` };
      }
      return {
        ok: false,
        message: `${provider.displayName} sign-in: ${err?.message || 'Create a passkey first.'}`
      };
    }
  }

  return {
    ok: false,
    message: `Browser Passkey sign-in requires HTTPS. Launch https://aeonzerox.github.io/Golden-Calendar/app/ to use ${provider.displayName}.`
  };
}

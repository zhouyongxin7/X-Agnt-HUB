import { cryptoFramework } from '@kit.CryptoArchitectureKit';
import { util } from '@kit.ArkTS';

/**
 * API-key encryption at rest.
 *
 * Keys are encrypted with AES-256-GCM before they touch preferences;
 * only the ciphertext (Base64 of IV || ciphertext || tag) is stored,
 * never plain text, and no key is bundled in source (BYOK).
 *
 * The data-encryption key is generated on first use and kept in the
 * app-private preferences file. Hardening step for release builds:
 * move that key material into HUKS (Universal Keystore Kit) so it
 * never leaves the secure environment — the encrypt/decrypt surface
 * below is the only place that needs to change.
 */
export class SecureKey {
  private static readonly IV_LENGTH: number = 12;
  private static readonly TAG_LENGTH: number = 16;

  /** Generate fresh AES-256 key material, returned Base64-encoded. */
  static async generateKeyMaterial(): Promise<string> {
    const generator: cryptoFramework.SymKeyGenerator =
      cryptoFramework.createSymKeyGenerator('AES256');
    const key: cryptoFramework.SymKey = await generator.generateSymKey();
    const encoded: cryptoFramework.DataBlob = await key.getEncoded();
    const base64 = new util.Base64Helper();
    return base64.encodeToStringSync(encoded.data);
  }

  private static async importKey(keyMaterialB64: string): Promise<cryptoFramework.SymKey> {
    const base64 = new util.Base64Helper();
    const raw: Uint8Array = base64.decodeSync(keyMaterialB64);
    const generator: cryptoFramework.SymKeyGenerator =
      cryptoFramework.createSymKeyGenerator('AES256');
    const blob: cryptoFramework.DataBlob = { data: raw };
    return generator.convertKey(blob);
  }

  private static randomIv(): Uint8Array {
    const iv: Uint8Array = new Uint8Array(SecureKey.IV_LENGTH);
    const rand: cryptoFramework.Random = cryptoFramework.createRandom();
    const blob: cryptoFramework.DataBlob = rand.generateRandomSync(SecureKey.IV_LENGTH);
    iv.set(blob.data);
    return iv;
  }

  /** Encrypt a plain-text API key. Returns Base64(IV || ciphertext || tag). */
  static async encrypt(keyMaterialB64: string, plain: string): Promise<string> {
    if (plain.length === 0) {
      return '';
    }
    const key: cryptoFramework.SymKey = await SecureKey.importKey(keyMaterialB64);
    const iv: Uint8Array = SecureKey.randomIv();
    const cipher: cryptoFramework.Cipher =
      cryptoFramework.createCipher('AES256|GCM|PKCS7');
    const ivSpec: cryptoFramework.IvParamsSpec = {
      iv: { data: iv },
      algName: 'IvParamsSpec'
    };
    await cipher.init(cryptoFramework.CryptoMode.ENCRYPT_MODE, key, ivSpec);
    const encoder = new util.TextEncoder();
    const input: cryptoFramework.DataBlob = { data: encoder.encodeInto(plain) };
    const output: cryptoFramework.DataBlob = await cipher.doFinal(input);
    const joined: Uint8Array = new Uint8Array(iv.length + output.data.length);
    joined.set(iv, 0);
    joined.set(output.data, iv.length);
    const base64 = new util.Base64Helper();
    return base64.encodeToStringSync(joined);
  }

  /** Decrypt a value produced by encrypt(). Throws on tampered data. */
  static async decrypt(keyMaterialB64: string, stored: string): Promise<string> {
    if (stored.length === 0) {
      return '';
    }
    const base64 = new util.Base64Helper();
    const joined: Uint8Array = base64.decodeSync(stored);
    if (joined.length <= SecureKey.IV_LENGTH + SecureKey.TAG_LENGTH) {
      throw new Error('加密数据损坏，请重新填写 API Key');
    }
    const iv: Uint8Array = joined.subarray(0, SecureKey.IV_LENGTH);
    const body: Uint8Array = joined.subarray(SecureKey.IV_LENGTH);
    const key: cryptoFramework.SymKey = await SecureKey.importKey(keyMaterialB64);
    const cipher: cryptoFramework.Cipher =
      cryptoFramework.createCipher('AES256|GCM|PKCS7');
    const ivSpec: cryptoFramework.IvParamsSpec = {
      iv: { data: iv },
      algName: 'IvParamsSpec'
    };
    await cipher.init(cryptoFramework.CryptoMode.DECRYPT_MODE, key, ivSpec);
    const input: cryptoFramework.DataBlob = { data: body };
    const output: cryptoFramework.DataBlob = await cipher.doFinal(input);
    const decoder = util.TextDecoder.create('utf-8');
    return decoder.decodeWithStream(output.data, { stream: false });
  }
}

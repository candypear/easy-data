package com.easydata.crypto;

import com.easydata.exception.BusinessException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;

/**
 * AES-256-GCM 敏感凭证加密服务（数据源密码与敏感配置统一加密，绝不记录明文）
 *
 * @author wzq
 * @date 2026-12-20
 */
@Service
public class AesGcmCryptoService {

    private static final String PREFIX = "v1:";
    private static final String TRANSFORMATION = "AES/GCM/NoPadding";
    private static final int IV_LENGTH_BYTES = 12;
    private static final int TAG_LENGTH_BITS = 128;

    private final SecretKey secretKey;
    private final SecureRandom secureRandom = new SecureRandom();

    public AesGcmCryptoService(@Value("${easydata.crypto.aes-key}") String aesKeyConfig) {
        this.secretKey = new SecretKeySpec(deriveKey256(aesKeyConfig), "AES");
    }

    /**
     * 使用 AES-256-GCM 加密明文
     *
     * @param plaintext 明文
     * @return 带版本前缀的 Base64 密文
     */
    public String encrypt(String plaintext) {
        if (plaintext == null) {
            return "";
        }
        try {
            byte[] iv = new byte[IV_LENGTH_BYTES];
            secureRandom.nextBytes(iv);
            Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            cipher.init(Cipher.ENCRYPT_MODE, secretKey, new GCMParameterSpec(TAG_LENGTH_BITS, iv));
            byte[] encrypted = cipher.doFinal(plaintext.getBytes(StandardCharsets.UTF_8));

            byte[] combined = new byte[iv.length + encrypted.length];
            System.arraycopy(iv, 0, combined, 0, iv.length);
            System.arraycopy(encrypted, 0, combined, iv.length, encrypted.length);
            return PREFIX + Base64.getEncoder().encodeToString(combined);
        } catch (GeneralSecurityException e) {
            throw new BusinessException("凭证加密失败");
        }
    }

    /**
     * 解密 AES-256-GCM 密文
     *
     * @param cipherText 带版本前缀的密文
     * @return 明文
     */
    public String decrypt(String cipherText) {
        if (!StringUtils.hasText(cipherText)) {
            return "";
        }
        try {
            String raw = cipherText.startsWith(PREFIX) ? cipherText.substring(PREFIX.length()) : cipherText;
            byte[] combined = Base64.getDecoder().decode(raw);
            if (combined.length <= IV_LENGTH_BYTES) {
                throw new BusinessException("密文格式损坏");
            }
            byte[] iv = new byte[IV_LENGTH_BYTES];
            byte[] encrypted = new byte[combined.length - IV_LENGTH_BYTES];
            System.arraycopy(combined, 0, iv, 0, IV_LENGTH_BYTES);
            System.arraycopy(combined, IV_LENGTH_BYTES, encrypted, 0, encrypted.length);

            Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            cipher.init(Cipher.DECRYPT_MODE, secretKey, new GCMParameterSpec(TAG_LENGTH_BITS, iv));
            byte[] plainBytes = cipher.doFinal(encrypted);
            return new String(plainBytes, StandardCharsets.UTF_8);
        } catch (GeneralSecurityException | IllegalArgumentException e) {
            throw new BusinessException("凭证解密失败，请核验加密密钥配置");
        }
    }

    private byte[] deriveKey256(String rawConfig) {
        if (StringUtils.hasText(rawConfig)) {
            try {
                byte[] decoded = Base64.getDecoder().decode(rawConfig.trim());
                if (decoded.length == 32) {
                    return decoded;
                }
            } catch (IllegalArgumentException ignored) {
            }
        }
        try {
            MessageDigest sha256 = MessageDigest.getInstance("SHA-256");
            return sha256.digest((rawConfig == null ? "easydata-fallback" : rawConfig).getBytes(StandardCharsets.UTF_8));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 不可用", e);
        }
    }
}

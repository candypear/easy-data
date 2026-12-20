package com.easydata.crypto;

import com.easydata.exception.BusinessException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * AES-256-GCM 凭证加密服务单元测试
 *
 * @author wzq
 * @date 2026-12-20
 */
class AesGcmCryptoServiceTest {

    @Test
    void shouldEncryptDecryptWithUniqueIvAndRejectTampering() {
        AesGcmCryptoService crypto = new AesGcmCryptoService("RWFzeURhdGFEZXZBZXMyNTZHem1LZXkyMDI2ISEhISE=");
        String plain = "CacheSuperSecret#2026";
        String c1 = crypto.encrypt(plain);
        String c2 = crypto.encrypt(plain);

        assertTrue(c1.startsWith("v1:"));
        assertNotEquals(c1, c2);
        assertEquals(plain, crypto.decrypt(c1));
        assertEquals(plain, crypto.decrypt(c2));

        // 篡改密文末尾字节应触发 GCM 认证标签校验失败
        String tampered = c1.substring(0, c1.length() - 2) + "AA";
        assertThrows(BusinessException.class, () -> crypto.decrypt(tampered));
    }
}

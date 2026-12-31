package so2.app;

import org.junit.Test;
import static org.junit.Assert.*;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.util.Arrays;

public class BackupCryptoTest {
    @Test public void encryptedBackupRoundTrips() throws Exception {
        byte[] plain="{\"format\":\"so2-analiz-backup\"}".getBytes(StandardCharsets.UTF_8);
        byte[] encrypted=BackupCrypto.encrypt(plain,"strong-passphrase".toCharArray());
        assertFalse(Arrays.equals(plain,encrypted));
        assertArrayEquals(plain,BackupCrypto.decrypt(encrypted,"strong-passphrase".toCharArray()));
    }
    @Test public void wrongPasswordIsRejected() throws Exception {
        byte[] encrypted=BackupCrypto.encrypt("private".getBytes(StandardCharsets.UTF_8),"strong-passphrase".toCharArray());
        try { BackupCrypto.decrypt(encrypted,"different-password".toCharArray()); fail("Expected authentication failure"); }
        catch(GeneralSecurityException expected) { }
    }
    @Test public void tamperingIsRejected() throws Exception {
        byte[] encrypted=BackupCrypto.encrypt("private".getBytes(StandardCharsets.UTF_8),"strong-passphrase".toCharArray());
        encrypted[encrypted.length-1]^=1;
        try { BackupCrypto.decrypt(encrypted,"strong-passphrase".toCharArray()); fail("Expected authentication failure"); }
        catch(GeneralSecurityException expected) { }
    }
    @Test public void weakPasswordIsRejected() throws Exception {
        try { BackupCrypto.encrypt(new byte[]{1},"short".toCharArray()); fail("Expected weak password rejection"); }
        catch(GeneralSecurityException expected) { }
    }
}

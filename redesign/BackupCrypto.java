package so2.app;

import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.PBEKeySpec;
import javax.crypto.spec.SecretKeySpec;

/** Password-based authenticated encryption for portable backups. */
public final class BackupCrypto {
    private static final int SALT_BYTES=16, IV_BYTES=12, TAG_BITS=128, ITERATIONS=210000;
    private static final byte[] MAGIC=new byte[]{'S','O','2','E',1};
    private BackupCrypto() {}

    public static byte[] encrypt(byte[] plaintext,char[] password) throws GeneralSecurityException {
        requirePassword(password);
        byte[] salt=new byte[SALT_BYTES],iv=new byte[IV_BYTES];
        SecureRandom random=new SecureRandom(); random.nextBytes(salt); random.nextBytes(iv);
        Cipher cipher=Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.ENCRYPT_MODE,derive(password,salt),new GCMParameterSpec(TAG_BITS,iv));
        cipher.updateAAD(MAGIC);
        byte[] encrypted=cipher.doFinal(plaintext);
        byte[] out=new byte[MAGIC.length+SALT_BYTES+IV_BYTES+encrypted.length];
        int p=0; System.arraycopy(MAGIC,0,out,p,MAGIC.length);p+=MAGIC.length;
        System.arraycopy(salt,0,out,p,SALT_BYTES);p+=SALT_BYTES;
        System.arraycopy(iv,0,out,p,IV_BYTES);p+=IV_BYTES;
        System.arraycopy(encrypted,0,out,p,encrypted.length);
        return out;
    }

    public static byte[] decrypt(byte[] payload,char[] password) throws GeneralSecurityException {
        requirePassword(password);
        if(payload==null||payload.length<MAGIC.length+SALT_BYTES+IV_BYTES+16)throw new GeneralSecurityException("Invalid encrypted backup");
        for(int i=0;i<MAGIC.length;i++)if(payload[i]!=MAGIC[i])throw new GeneralSecurityException("Unsupported encrypted backup");
        int p=MAGIC.length; byte[] salt=new byte[SALT_BYTES],iv=new byte[IV_BYTES];
        System.arraycopy(payload,p,salt,0,SALT_BYTES);p+=SALT_BYTES;
        System.arraycopy(payload,p,iv,0,IV_BYTES);p+=IV_BYTES;
        byte[] encrypted=new byte[payload.length-p];System.arraycopy(payload,p,encrypted,0,encrypted.length);
        Cipher cipher=Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.DECRYPT_MODE,derive(password,salt),new GCMParameterSpec(TAG_BITS,iv));
        cipher.updateAAD(MAGIC);
        return cipher.doFinal(encrypted);
    }

    public static String toHex(byte[] bytes) {
        char[] out=new char[bytes.length*2]; char[] digits="0123456789abcdef".toCharArray();
        for(int i=0;i<bytes.length;i++){int v=bytes[i]&255;out[i*2]=digits[v>>>4];out[i*2+1]=digits[v&15];}
        return new String(out);
    }
    public static byte[] fromHex(String value) throws GeneralSecurityException {
        if(value==null||value.length()<2||value.length()%2!=0||value.length()>12*1024*1024)throw new GeneralSecurityException("Invalid encrypted backup data");
        byte[] out=new byte[value.length()/2];
        for(int i=0;i<out.length;i++){
            int hi=Character.digit(value.charAt(i*2),16),lo=Character.digit(value.charAt(i*2+1),16);
            if(hi<0||lo<0)throw new GeneralSecurityException("Invalid encrypted backup data");
            out[i]=(byte)((hi<<4)|lo);
        }
        return out;
    }

    private static SecretKey derive(char[] password,byte[] salt) throws GeneralSecurityException {
        PBEKeySpec spec=new PBEKeySpec(password,salt,ITERATIONS,256);
        try {
            SecretKeyFactory factory=SecretKeyFactory.getInstance("PBKDF2WithHmacSHA1");
            return new SecretKeySpec(factory.generateSecret(spec).getEncoded(),"AES");
        } finally { spec.clearPassword(); }
    }
    private static void requirePassword(char[] password) throws GeneralSecurityException {
        if(password==null||password.length<10)throw new GeneralSecurityException("Password must contain at least 10 characters");
    }
}

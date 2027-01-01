package org.example.kural;
import android.content.*;
import android.security.keystore.*;
import java.security.KeyStore;
import javax.crypto.*;
import javax.crypto.spec.GCMParameterSpec;
import java.util.Base64;
final class Vault {
 static final String alias="kural.voice.v1";
 static SecretKey key()throws Exception{
  KeyStore ks=KeyStore.getInstance("AndroidKeyStore");ks.load(null);
  if(ks.containsAlias(alias))return (SecretKey)ks.getKey(alias,null);
  KeyGenerator g=KeyGenerator.getInstance("AES","AndroidKeyStore");
  g.init(new KeyGenParameterSpec.Builder(alias,KeyProperties.PURPOSE_ENCRYPT|KeyProperties.PURPOSE_DECRYPT)
    .setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).build());
  return g.generateKey();
 }
 static void save(SharedPreferences prefs,String token)throws Exception{
  Cipher c=Cipher.getInstance("AES/GCM/NoPadding");c.init(Cipher.ENCRYPT_MODE,key());
  String enc=Base64.getEncoder().encodeToString(c.doFinal(token.getBytes("UTF-8")));
  prefs.edit().putString("cloud",enc).putString("iv",Base64.getEncoder().encodeToString(c.getIV())).apply();
 }
 static String read(SharedPreferences prefs)throws Exception{
  if(!prefs.contains("cloud"))return "";
  Cipher c=Cipher.getInstance("AES/GCM/NoPadding");
  c.init(Cipher.DECRYPT_MODE,key(),new GCMParameterSpec(128,Base64.getDecoder().decode(prefs.getString("iv",""))));
  return new String(c.doFinal(Base64.getDecoder().decode(prefs.getString("cloud",""))),"UTF-8");
 }
}

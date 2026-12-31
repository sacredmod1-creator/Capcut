// SPDX-License-Identifier: AGPL-3.0-or-later
// Run with Java 21 and Google's apksig 9.2.1 jar, see docs/STUDIO_INSTALL_AND_SIGNING.md.
// Password is read from a private file, never command-line text or stdout.
import com.android.apksig.ApkSigner;
import com.android.apksig.ApkVerifier;
import java.io.*;
import java.nio.file.*;
import java.security.*;
import java.security.cert.X509Certificate;
import java.util.*;

class SignStudioApk {
    private static final String STUDIO_CERT_SHA256 = "9c45fe825bf5dde1eae67c11307ddc4621f68f0d8396262d9696006da949550d";
    public static void main(String[] args) throws Exception {
        if (args.length != 4) throw new IllegalArgumentException("input.apk output.apk private.p12 password-file");
        File input = new File(args[0]), output = new File(args[1]);
        if (input.getCanonicalFile().equals(output.getCanonicalFile())) throw new IllegalArgumentException("Use a separate output file");
        char[] password = Files.readString(Path.of(args[3])).stripTrailing().toCharArray();
        KeyStore store = KeyStore.getInstance("PKCS12");
        try (InputStream in = new FileInputStream(args[2])) { store.load(in,password); }
        PrivateKey key=(PrivateKey)store.getKey("emocutstudio",password);
        if(key==null) throw new IllegalArgumentException("Studio key alias not found");
        List<X509Certificate> certs = new ArrayList<>();
        for (java.security.cert.Certificate c : store.getCertificateChain("emocutstudio")) certs.add((X509Certificate)c);
        Arrays.fill(password,'\0');
        String fingerprint = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(certs.get(0).getEncoded()));
        if (!STUDIO_CERT_SHA256.equals(fingerprint)) throw new IllegalStateException("Refusing a different Studio signing identity");
        ApkSigner.SignerConfig config = new ApkSigner.SignerConfig.Builder("EmoCutStudio",key,certs).build();
        new ApkSigner.Builder(List.of(config)).setInputApk(input).setOutputApk(output)
            .setMinSdkVersion(29).setV1SigningEnabled(false).setV2SigningEnabled(true)
            .setV3SigningEnabled(true).setV4SigningEnabled(false).setOtherSignersSignaturesPreserved(false).build().sign();
        ApkVerifier.Result result = new ApkVerifier.Builder(output).setMinCheckedPlatformVersion(29).build().verify();
        if (!result.isVerified() || result.getSignerCertificates().size()!=1)
            throw new IllegalStateException("APK signature verification failed: "+result.getErrors());
        if (!result.getSignerCertificates().get(0).equals(certs.get(0))) throw new IllegalStateException("Incorrect signer");
        System.out.println("Verified Studio certificate SHA256="+fingerprint);
        System.out.println("Verified signed APK bytes="+output.length());
    }
}

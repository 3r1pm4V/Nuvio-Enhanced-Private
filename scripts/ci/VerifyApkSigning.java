import com.android.apksig.ApkVerifier;
import java.io.File;
import java.security.MessageDigest;
import java.security.cert.X509Certificate;
import java.util.HexFormat;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** Machine-readable signing identity via the Android SDK's own verifier API. */
public class VerifyApkSigning {
    private static String fingerprint(X509Certificate certificate) throws Exception {
        if (certificate == null) throw new IllegalStateException("Missing signer certificate");
        return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(certificate.getEncoded()));
    }

    public static void main(String[] args) throws Exception {
        if (args.length != 1) throw new IllegalArgumentException("APK path required");
        ApkVerifier.Result result = new ApkVerifier.Builder(new File(args[0])).build().verify();
        if (!result.isVerified()) {
            System.err.println("APK verification failed: " + result.getErrors());
            System.exit(1);
        }
        List<X509Certificate> primary = result.getSignerCertificates();
        if (primary.size() != 1) {
            System.err.println("Expected exactly one verified APK signer, got " + primary.size());
            System.exit(2);
        }
        Set<String> digests = new LinkedHashSet<>();
        digests.add(fingerprint(primary.get(0)));
        // Inspect all supported signature schemes, not only the newest SDK's signer.
        // Reflection is used only for the fixed public method names because SDK versions differ.
        for (String method : List.of("getV1SchemeSigners", "getV2SchemeSigners",
                "getV3SchemeSigners", "getV31SchemeSigners", "getV32SchemeSigners")) {
            java.lang.reflect.Method getter;
            try {
                getter = result.getClass().getMethod(method);
            } catch (NoSuchMethodException unavailableOnOlderSdk) {
                if (method.equals("getV32SchemeSigners") || method.equals("getV31SchemeSigners")) continue;
                throw unavailableOnOlderSdk;
            }
            for (Object signer : (List<?>) getter.invoke(result)) {
                X509Certificate certificate = (X509Certificate) signer.getClass()
                    .getMethod("getCertificate").invoke(signer);
                digests.add(fingerprint(certificate));
            }
        }
        for (String digest : digests) System.out.println("CERT_SHA256=" + digest);
        if (digests.size() != 1) {
            System.err.println("Different signer certificates across APK signature schemes");
            System.exit(3);
        }
    }
}

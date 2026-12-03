import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermissions;
import java.security.KeyFactory;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.PrivateKey;
import java.security.SecureRandom;
import java.security.Signature;
import java.security.spec.PKCS8EncodedKeySpec;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Base64;

/**
 * Offline publisher tool. It is NOT part of the product build (tools/ is outside the Maven source tree).
 *
 * The private key lives only in a file on the publisher's machine, never in source control.
 *
 * Generate a new key pair (prints the public key to paste into LicenseManager.EMBEDDED_PUBLIC_KEY):
 *   java tools/license-signer/LicenseSigner.java generate --out "%LOCALAPPDATA%\ShinobiMate-Signing\license-signing-private.pk8"
 *
 * Sign a key:
 *   java tools/license-signer/LicenseSigner.java sign --key "<private key file>" --level ADVANCED --days 365
 *
 * Levels: ADVANCED or SPECIAL. The key format matches LicenseKeyData / LicenseManager.parseKey.
 */
public final class LicenseSigner {
    private LicenseSigner() { }

    public static void main(String[] args) throws Exception {
        if (args.length == 0) { usage(); return; }
        switch (args[0]) {
            case "generate" -> generate(Path.of(option(args, "--out")));
            case "sign" -> System.out.println(sign(Path.of(option(args, "--key")), option(args, "--level"), Integer.parseInt(option(args, "--days"))));
            default -> usage();
        }
    }

    private static void usage() {
        System.out.println("generate --out <private-key-file>");
        System.out.println("sign --key <private-key-file> --level ADVANCED|SPECIAL --days <1-3650>");
    }

    private static String option(String[] args, String name) {
        for (int i = 1; i < args.length - 1; i++) if (args[i].equals(name)) return args[i + 1];
        throw new IllegalArgumentException("Missing " + name);
    }

    static void generate(Path out) throws Exception {
        if (Files.exists(out)) throw new IllegalStateException("Refusing to overwrite an existing key: " + out);
        KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
        generator.initialize(3072, new SecureRandom());
        KeyPair pair = generator.generateKeyPair();
        Files.createDirectories(out.toAbsolutePath().getParent());
        Files.writeString(out, Base64.getEncoder().encodeToString(pair.getPrivate().getEncoded()), StandardCharsets.US_ASCII);
        try { Files.setPosixFilePermissions(out, PosixFilePermissions.fromString("rw-------")); } catch (UnsupportedOperationException ignored) { }
        System.out.println("Private key written to: " + out.toAbsolutePath());
        System.out.println("Public key (paste into LicenseManager.EMBEDDED_PUBLIC_KEY):");
        System.out.println(Base64.getEncoder().encodeToString(pair.getPublic().getEncoded()));
    }

    static String sign(Path keyFile, String level, int days) throws Exception {
        if (!level.equals("ADVANCED") && !level.equals("SPECIAL")) throw new IllegalArgumentException("Level must be ADVANCED or SPECIAL");
        if (days < 1 || days > 3650) throw new IllegalArgumentException("Days must be 1-3650");
        byte[] encoded = Base64.getDecoder().decode(Files.readString(keyFile, StandardCharsets.US_ASCII).trim());
        PrivateKey key = KeyFactory.getInstance("RSA").generatePrivate(new PKCS8EncodedKeySpec(encoded));
        LocalDateTime issued = LocalDateTime.now();
        byte[] id = new byte[8];
        new SecureRandom().nextBytes(id);
        String keyId = Base64.getEncoder().encodeToString(id).substring(0, 11);
        String raw = String.format("%s|%s|%d|%s|%s", "1.0", level, days, issued.format(DateTimeFormatter.ISO_LOCAL_DATE_TIME), keyId);
        Signature signature = Signature.getInstance("SHA256withRSA");
        signature.initSign(key);
        signature.update(raw.getBytes(StandardCharsets.UTF_8));
        String signed = raw + "|" + Base64.getEncoder().encodeToString(signature.sign());
        return Base64.getEncoder().encodeToString(signed.getBytes(StandardCharsets.UTF_8));
    }
}
